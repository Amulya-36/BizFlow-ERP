package com.tenantflow;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.util.Objects;

final class InvoicePdf {
    private static final Color INK = new Color(26, 36, 59);
    private static final Color LIGHT = new Color(235, 240, 252);

    private InvoicePdf() {}

    static byte[] render(Invoice invoice) {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 42, 42, 42, 42);
        PdfWriter.getInstance(document, buffer);
        document.open();
        document.add(new Paragraph("TAX INVOICE", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 25, INK)));
        document.add(new Paragraph(invoice.invoiceNumber + "   |   " + invoice.issuedDate));

        PdfPTable parties = new PdfPTable(2);
        parties.setWidthPercentage(100);
        parties.setSpacingBefore(18);
        parties.setSpacingAfter(18);
        cell(parties, "SUPPLIER\n" + invoice.tenant.companyName + "\n" + value(invoice.tenant.address)
            + "\nGSTIN: " + value(invoice.tenant.gstNumber) + "\n" + value(invoice.tenant.phone), true);
        cell(parties, "BILL TO\n" + invoice.customer.name + "\n" + value(invoice.customer.billingAddress)
            + "\nGSTIN: " + value(invoice.customer.gstNumber) + "\n" + value(invoice.customer.phone), true);
        document.add(parties);

        PdfPTable items = new PdfPTable(new float[]{3, 1, 2, 1, 2, 2});
        items.setWidthPercentage(100);
        items.setHeaderRows(1);
        for (String heading : new String[]{"Item", "Qty", "Rate", "GST %", "GST", "Total"}) {
            cell(items, heading, true);
        }
        for (InvoiceItem item : invoice.items) {
            cell(items, item.productName + "\n" + item.sku, false);
            cell(items, Integer.toString(item.quantity), false);
            cell(items, item.unitPrice.toPlainString(), false);
            cell(items, item.taxRate.toPlainString(), false);
            cell(items, item.taxAmount.toPlainString(), false);
            cell(items, item.lineTotal.toPlainString(), false);
        }
        document.add(items);

        PdfPTable totals = new PdfPTable(2);
        totals.setHorizontalAlignment(Element.ALIGN_RIGHT);
        totals.setWidthPercentage(55);
        totals.setSpacingBefore(14);
        String[] labels = {"Subtotal", "CGST", "SGST", "Grand total (INR)", "Payment status"};
        String[] values = {invoice.subtotal.toPlainString(), invoice.cgstTotal.toPlainString(),
            invoice.sgstTotal.toPlainString(), invoice.grandTotal.toPlainString(), invoice.status.name()};
        for (int i = 0; i < labels.length; i++) {
            cell(totals, labels[i], i >= 3);
            cell(totals, values[i], i >= 3);
        }
        document.add(totals);
        document.close();
        return buffer.toByteArray();
    }

    private static String value(String text) { return Objects.toString(text, ""); }

    private static void cell(PdfPTable table, String value, boolean highlighted) {
        PdfPCell cell = new PdfPCell(new Phrase(value, FontFactory.getFont(FontFactory.HELVETICA, 10, INK)));
        cell.setPadding(9);
        cell.setBorderColor(LIGHT);
        if (highlighted) {
            cell.setBackgroundColor(LIGHT);
        }
        table.addCell(cell);
    }
}
