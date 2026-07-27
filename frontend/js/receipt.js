function getPdfKit() {
  return window.jspdf && window.jspdf.jsPDF ? window.jspdf.jsPDF : null;
}

function formatSlipAddress(order) {
  const lines = [];
  if (order.buildingName) lines.push(order.buildingName);
  if (order.street) lines.push(order.street);
  const cityLine = [order.city, order.state, order.pincode, order.country].filter(Boolean).join(", ");
  if (cityLine) lines.push(cityLine);
  return lines;
}

function normalizeSlipText(slipText) {
  return String(slipText || "")
    .replace(/\r/g, "")
    .split("\n")
    .map((line) => line.trim())
    .filter(Boolean);
}

function downloadOrderSlipPdf(order, slipText) {
  const PdfDoc = getPdfKit();
  if (!PdfDoc) throw new Error("PDF library could not load. Please refresh and try again.");

  const doc = new PdfDoc({ unit: "mm", format: "a4" });
  const pageWidth = doc.internal.pageSize.getWidth();
  const pageHeight = doc.internal.pageSize.getHeight();
  const margin = 12;
  const contentWidth = pageWidth - margin * 2;
  const rightColWidth = 62;
  const leftColWidth = contentWidth - rightColWidth - 8;

  const theme = {
    page: [250, 248, 244],
    card: [255, 255, 255],
    line: [205, 205, 205],
    ink: [44, 48, 54],
    muted: [90, 96, 104],
    title: [55, 60, 68],
    accent: [53, 58, 66],
    softFill: [245, 245, 243]
  };

  const setText = (text, x, y, options = {}) => {
    doc.setFont("helvetica", options.bold ? "bold" : "normal");
    doc.setFontSize(options.size || 10);
    doc.setTextColor(...(options.color || theme.ink));
    doc.text(String(text), x, y, options);
  };

  const wrapText = (text, maxWidth) => doc.splitTextToSize(String(text || ""), maxWidth);

  const fillPage = () => {
    doc.setFillColor(...theme.page);
    doc.rect(0, 0, pageWidth, pageHeight, "F");
  };

  const formatDate = (value) => {
    if (!value) return "-";
    const parsed = new Date(value);
    if (Number.isNaN(parsed.getTime())) return String(value);
    return parsed.toLocaleDateString("en-GB");
  };

  const addDays = (value, days) => {
    const parsed = value ? new Date(value) : new Date();
    if (Number.isNaN(parsed.getTime())) return new Date();
    parsed.setDate(parsed.getDate() + days);
    return parsed;
  };

  const ensureSpace = (y, requiredHeight) => {
    if (y + requiredHeight < pageHeight - 22) return y;
    doc.addPage();
    fillPage();
    drawPageFrame();
    return 52;
  };

  const drawPageFrame = () => {
    doc.setDrawColor(...theme.line);
    doc.setLineWidth(0.4);
    doc.roundedRect(margin, 10, contentWidth, pageHeight - 20, 5, 5, "S");
  };

  const drawHeader = () => {
    setText("", margin + 2, 19, { size: 10.5, bold: true, color: theme.title });
    setText("Zaman Market", margin + 2, 24.5, { size: 14, bold: true, color: theme.title });
    const addressLines = ["Kawla Bazar", "Ashkona, Dhaka 1230"];
    setText(addressLines[0], margin + 2, 30, { size: 8.6, color: theme.muted });
    setText(addressLines[1], margin + 2, 35, { size: 8.6, color: theme.muted });

    doc.setDrawColor(...theme.line);
    doc.setFillColor(255, 255, 255);
    doc.roundedRect(pageWidth - margin - 58, 14, 58, 18, 1.5, 1.5, "S");
    setText("Upload Logo", pageWidth - margin - 29, 25.4, { size: 10, bold: true, color: theme.muted, align: "center" });  

    setText("ECOMMERCE", pageWidth - margin - 6, 47, { size: 16, bold: true, color: theme.title, align: "right" });
    setText("INVOICE", pageWidth - margin - 6, 57, { size: 16, bold: true, color: theme.title, align: "right" });
  };

  const drawMetaCard = (y) => {
    const invoiceDate = formatDate(order.orderDate);
    const dueDate = formatDate(addDays(order.orderDate, 14));

    setText("Invoice #", pageWidth - margin - 32, y + 3, { size: 8.6, bold: true, color: theme.title, align: "right" });
    setText(String(order.orderId || "0000007").padStart(7, "0"), pageWidth - margin - 4, y + 3, { size: 8.8, color: theme.ink, align: "right" });

    setText("Invoice date", pageWidth - margin - 32, y + 9, { size: 8.6, bold: true, color: theme.title, align: "right" });
    setText(invoiceDate, pageWidth - margin - 4, y + 9, { size: 8.8, color: theme.ink, align: "right" });

    setText("Due date", pageWidth - margin - 32, y + 15, { size: 8.6, bold: true, color: theme.title, align: "right" });
    setText(dueDate, pageWidth - margin - 4, y + 15, { size: 8.8, color: theme.ink, align: "right" });
  };

  const drawBillTo = (y) => {
    setText("   Bill To", margin, y + 3, { size: 8.8, bold: true, color: theme.title });
    setText(order.email || "Customer Name", margin + 2, y + 10, { size: 11, color: theme.title });

    const addressLines = formatSlipAddress(order);
    const billAddress = addressLines.length ? addressLines : ["  1234 Customer St.", "  Customer Town, ST 12345"];
    setText(billAddress[0], margin+2, y + 16, { size: 8.5,bold: true, color: theme.muted });
    if (billAddress[1]) setText(billAddress[1], margin+2, y + 21, { size: 8.5, color: theme.muted });
    if (billAddress[2]) setText(billAddress[2], margin+2, y + 26, { size: 8.5, color: theme.muted });
  };

  const drawTableHeader = (y) => {
    doc.setFillColor(...theme.accent);
    doc.rect(margin, y, contentWidth, 9, "F");
    setText("QTY", margin + 5, y + 6, { size: 8, bold: true, color: [255, 255, 255] });
    setText("Description", margin + 18, y + 6, { size: 8, bold: true, color: [255, 255, 255] });
    setText("Unit Price", pageWidth - margin - 28, y + 6, { size: 8, bold: true, color: [255, 255, 255], align: "right" });
    setText("Amount", pageWidth - margin - 6, y + 6, { size: 8, bold: true, color: [255, 255, 255], align: "right" });
  };

  fillPage();
  drawPageFrame();
  drawHeader();

  let y = 74;
  drawMetaCard(70);
  drawBillTo(86);
  y = 126;
  drawTableHeader(y);
  y += 13;

  (order.items || []).forEach((item, index) => {
    const quantity = Number(item.quantity || 1);
    const unitPrice = Number(item.orderedProductPrice || 0);
    const amount = unitPrice * quantity;
    y = ensureSpace(y, 16);

    doc.setFillColor(index % 2 === 0 ? 255 : 250, index % 2 === 0 ? 255 : 250, index % 2 === 0 ? 255 : 250);
    doc.rect(margin, y, contentWidth, 12, "F");

    const itemName = wrapText(item.productName || "Item", 92);
    setText(String(quantity), margin + 6, y + 8.2, { size: 9, bold: true, color: theme.ink });
    setText(itemName, margin + 18, y + 8.2, { size: 9.1, bold: true, color: theme.ink });
    setText(`${unitPrice.toFixed(2)}`, pageWidth - margin - 28, y + 8.2, { size: 8.8, color: theme.muted, align: "right" });
    setText(`${amount.toFixed(2)}`, pageWidth - margin - 6, y + 8.2, { size: 9.2, bold: true, color: theme.ink, align: "right" });
    y += 14;
  });

  y = ensureSpace(y, 24);
  doc.setDrawColor(...theme.line);
  doc.line(margin, y, pageWidth - margin, y);
  setText("Subtotal", pageWidth - margin - 56, y + 6, { size: 9, color: theme.title, align: "right" });
  setText(`${Number(order.totalAmount || 0).toFixed(2)}`, pageWidth - margin - 6, y + 6, { size: 9, color: theme.ink, align: "right" });

  y += 6;
  setText("Discount (5%)", pageWidth - margin - 56, y + 12, { size: 9, color: theme.title, align: "right" });
  setText(`${(Number(order.totalAmount || 0) * 0.05).toFixed(2)}`, pageWidth - margin - 6, y + 12, { size: 9, color: theme.ink, align: "right" });

  setText("Sales Tax (2%)", pageWidth - margin - 56, y + 18, { size: 9, color: theme.title, align: "right" });
  setText(`${(Number(order.totalAmount || 0) * 0.02).toFixed(2)}`, pageWidth - margin - 6, y + 18, { size: 9, color: theme.ink, align: "right" });

  y += 22;
  y = ensureSpace(y, 24);
  const grandTotal = Number(order.totalAmount || 0) * 1.05;
  doc.setFillColor(...theme.softFill);
  doc.rect(margin + 92, y, contentWidth - 92, 18, "F");
  doc.setDrawColor(...theme.line);
  doc.line(margin + 92, y, pageWidth - margin, y);
  doc.line(margin + 92, y + 18, pageWidth - margin, y + 18);
  setText("Total (BDT)", pageWidth - margin - 56, y + 12, { size: 9.2, bold: true, color: theme.title, align: "right" });
  setText(`${grandTotal.toFixed(2)}`, pageWidth - margin - 6, y + 12, { size: 10.5, bold: true, color: theme.ink, align: "right" });

  y += 30;
  y = ensureSpace(y, 24);
  setText("  Terms and Conditions", margin, pageHeight - 22, { size: 8.8, bold: true, color: theme.title });
  const notes = normalizeSlipText(slipText);
  const noteBody = notes.length ? notes.join(" ") : `Payment method: ${order.paymentMethod || "COD"}`;
  setText("   Payment is due in 14 days", margin, pageHeight - 17, { size: 7.8, color: theme.muted });
 //setText(wrapText(noteBody, 170), margin, pageHeight - 12.5, { size: 7.8, color: theme.muted });

 doc.save(`ordered-${order.email}.pdf`);
}
