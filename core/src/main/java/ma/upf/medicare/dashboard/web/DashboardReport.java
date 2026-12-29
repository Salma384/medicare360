package ma.upf.medicare.dashboard.web;

import java.io.*;
import java.util.*;
import ma.upf.medicare.dashboard.model.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.*;
import org.apache.poi.xssf.usermodel.*;
import org.apache.poi.ss.usermodel.*;

final class DashboardReport {
    private record Line(String title, Object value, double fraction) {}
    private final List<Line> lines = new ArrayList<>();
    private final ResourceBundle bundle;

    static byte[] render(DashboardSnapshotDto data, Locale locale, String format) throws IOException {
        var report = new DashboardReport(data, locale);
        var out = new ByteArrayOutputStream();
        if ("pdf".equals(format)) report.pdf(out);
        else if ("xlsx".equals(format)) report.excel(out);
        else throw new IllegalArgumentException();
        return out.toByteArray();
    }

    private String label(String key) { return bundle.getString("dashboard." + key); }

    private boolean metric(String key, IndicatorStatus status, Object value, double ratio) {
        if (status == IndicatorStatus.RESTRICTED) return false;
        boolean available = status == IndicatorStatus.AVAILABLE;
        lines.add(new Line(label("kpi."+key+".title"), available ? value : label("status.scope"), available ? ratio : -1));
        return available;
    }

    private DashboardReport(DashboardSnapshotDto data, Locale locale) {
        bundle = ResourceBundle.getBundle("i18n.dashboard", locale);
        var p = data.period();
        lines.add(new Line(label("period.label"), p.startDate()+" / "+p.endDate(), -1));
        lines.add(new Line(label("updated.label"), data.generatedAt().toString(), -1));
        if (p.clinic()!=null) lines.add(new Line(label("clinic"),p.clinic().toString(),-1));
        if (p.service()!=null) lines.add(new Line(label("service"),p.service(),-1));
        if (p.doctor()!=null) lines.add(new Line(label("doctor"),p.doctor().toString(),-1));
        var o = data.occupancy();
        if (metric("occupancy",o.status(),o.occupancyRatePercent()+" %",o.occupancyRatePercent()/100))
            lines.add(new Line(label("kpi.occupancy.detail"),o.bookedSlots()+" / "+o.availableSlots(),-1));
        var c = data.consultations();
        if (metric("consultations",c.status(),c.totalConsultations(),-1))
            c.countByStatus().forEach((k,n) -> lines.add(new Line(k,n,n/(double)Math.max(1,c.totalConsultations()))));
        var r = data.revenue();
        metric("revenue",r.status(),r.totalAmount()+" "+r.currency(),-1);
        var d = data.topDiagnostics();
        if (metric("diagnostics",d.status(),d.top10().size(),-1)) {
            long max = d.top10().stream().mapToLong(DiagnosticRankDto::count).max().orElse(1);
            for (var item : d.top10())
                lines.add(new Line(item.cim10Code()+" "+item.label(),item.count(),item.count()/(double)Math.max(1,max)));
        }
        var s = data.stockOuts();
        if (metric("stockouts",s.status(),s.totalOutOfStock(),-1))
            for (var item : s.items())
                lines.add(new Line(item.medicationCode()+" "+item.medicationName(),item.currentStock()+" / "+item.threshold(),-1));
    }

    private void excel(OutputStream out) throws IOException {
        try (var book = new XSSFWorkbook()) {
            var sheet = book.createSheet("MediCare360");
            sheet.createFreezePane(0,1);
            sheet.setColumnWidth(0, 62*256);
            sheet.setColumnWidth(1, 45*256);
            sheet.setColumnWidth(2, 25*256);
            var style = book.createCellStyle();
            style.setFillForegroundColor(IndexedColors.DARK_TEAL.getIndex());
            style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            var font = book.createFont();
            font.setBold(true);
            font.setColor(IndexedColors.WHITE.getIndex());
            style.setFont(font);
            var header = sheet.createRow(0);
            header.setHeightInPoints(26);
            for (int i=0;i<3;i++) header.createCell(i).setCellStyle(style);
            header.getCell(0).setCellValue("MediCare360  /  "+label("title"));
            int index = 1;
            for (Line line : lines) {
                var row = sheet.createRow(index++);
                row.createCell(0).setCellValue(line.title());
                var cell = row.createCell(1);
                if (line.value() instanceof Number n) cell.setCellValue(n.doubleValue());
                else cell.setCellValue(line.value().toString());
                if (line.fraction()>=0)
                    row.createCell(2).setCellValue("█".repeat((int)Math.round(20*Math.min(1,line.fraction()))));
            }
            book.write(out);
        }
    }

    private void pdf(OutputStream out) throws IOException {
        try (var doc = new PDDocument()) {
            var font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            for (int start=0;start<lines.size();start+=22) {
                var page = new PDPage();
                doc.addPage(page);
                try (var canvas = new PDPageContentStream(doc,page)) {
                    canvas.setNonStrokingColor(.03f,.16f,.31f);
                    canvas.addRect(32,700,548,56);
                    canvas.fill();
                    canvas.setNonStrokingColor(1f);
                    text(canvas,font,"MediCare360   /   "+label("title")+"     "+doc.getNumberOfPages(),48,723,15,510);
                    int y=670;
                    for (Line line : lines.subList(start,Math.min(start+22,lines.size()))) {
                        canvas.setNonStrokingColor(.05f,.2f,.32f);
                        text(canvas,font,line.title(),44,y,10,280);
                        text(canvas,font,line.value().toString(),330,y,10,240);
                        if (line.fraction()>0) {
                            canvas.setNonStrokingColor(0f,.6f,.57f);
                            canvas.addRect(450,y, (float)Math.min(1,line.fraction())*115,8);
                            canvas.fill();
                        }
                        y-=28;
                    }
                }
            }
            doc.save(out);
        }
    }

    private static void text(PDPageContentStream canvas, PDFont font, String value,
                             int x,int y,int size,int width) throws IOException {
        String clean = value.replaceAll("[^ -~À-ÿ°]","?");
        if (clean.length()>150) clean=clean.substring(0,150);
        while (font.getStringWidth(clean)*size/1000 > width) clean=clean.substring(0,clean.length()-1);
        canvas.beginText();
        canvas.setFont(font,size);
        canvas.newLineAtOffset(x,y);
        canvas.showText(clean);
        canvas.endText();
    }
}
