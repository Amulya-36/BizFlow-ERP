package com.tenantflow.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.Phrase;
import com.tenantflow.entity.Invoice;
import com.tenantflow.entity.InvoiceItem;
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
        document.addTitle("BizFlow ERP | " + invoice.getInvoiceNumber());
        document.open();
        document.add(new Paragraph("BizFlow ERP", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, INK)));
        document.add(new Paragraph("TAX INVOICE", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 25, INK)));
        document.add(new Paragraph(invoice.getInvoiceNumber() + "   |   " + invoice.getIssuedDate()));

        PdfPTable parties = new PdfPTable(2);
        parties.setWidthPercentage(100);
        parties.setSpacingBefore(18);
        parties.setSpacingAfter(18);
        cell(parties, "SUPPLIER\n" + invoice.getTenant().getCompanyName() + "\n" + value(invoice.getTenant().getAddress())
            + "\nGSTIN: " + value(invoice.getTenant().getGstNumber()) + "\n" + value(invoice.getTenant().getPhone()), true);
        var customer = invoice.getCustomer();
        String gstNumber = customer.getGstNumber();
        String customerGstin = gstNumber == null || gstNumber.isBlank() ? "" : "\nGSTIN: " + gstNumber;
        cell(parties, "BILL TO\n" + customer.getName() + "\n" + value(customer.getBillingAddress())
            + customerGstin + "\n" + value(customer.getPhone()), true);
        document.add(parties);

        PdfPTable items = new PdfPTable(new float[]{3, 1, 2, 1, 2, 2});
        items.setWidthPercentage(100);
        items.setHeaderRows(1);
        for (String heading : new String[]{"Item", "Qty", "Rate", "GST %", "GST", "Total"}) {
            cell(items, heading, true);
        }
        for (InvoiceItem item : invoice.getItems()) {
            cell(items, item.getProductName() + "\n" + item.getSku(), false);
            cell(items, Integer.toString(item.getQuantity()), false);
            cell(items, item.getUnitPrice().toPlainString(), false);
            cell(items, item.getTaxRate().toPlainString(), false);
            cell(items, item.getTaxAmount().toPlainString(), false);
            cell(items, item.getLineTotal().toPlainString(), false);
        }
        document.add(items);

        PdfPTable totals = new PdfPTable(2);
        totals.setHorizontalAlignment(Element.ALIGN_RIGHT);
        totals.setWidthPercentage(55);
        totals.setSpacingBefore(14);
        String[] labels = {"Subtotal", "CGST", "SGST", "Grand total (INR)", "Payment status"};
        String[] values = {invoice.getSubtotal().toPlainString(), invoice.getCgstTotal().toPlainString(),
            invoice.getSgstTotal().toPlainString(), invoice.getGrandTotal().toPlainString(), invoice.getStatus().name()};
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
