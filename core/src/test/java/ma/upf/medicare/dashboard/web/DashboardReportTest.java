package ma.upf.medicare.dashboard.web;

import java.io.*;
import java.time.*;
import java.util.*;
import ma.upf.medicare.dashboard.model.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DashboardReportTest {
    @Test void roundTripWithoutRestrictedFields() throws Exception {
        var period = new DashboardPeriod(LocalDate.now(),LocalDate.now(),1L,"=DATA",2L,"hiddenOwner");
        var dto = new DashboardSnapshotDto(period, Instant.now(),
                new OccupancyIndicatorDto(IndicatorStatus.AVAILABLE,1,2,50,""),
                ConsultationsIndicatorDto.restricted(),RevenueIndicatorDto.restricted(),
                DiagnosticsTopIndicatorDto.restricted(),StockOutIndicatorDto.restricted());
        try (var doc = Loader.loadPDF(DashboardReport.render(dto,Locale.FRENCH,"pdf"))) {
            String text = new PDFTextStripper().getText(doc);
            assertTrue(text.contains("50.0 %"));
            assertFalse(text.contains("hiddenOwner"));
            assertFalse(text.contains("diagnostic"));
        }
        try (var book = new XSSFWorkbook(new ByteArrayInputStream(DashboardReport.render(dto,Locale.ENGLISH,"xlsx")))) {
            var sheet = book.getSheetAt(0);
            assertEquals("=DATA",sheet.getRow(4).getCell(1).getStringCellValue());
            assertEquals(7,sheet.getLastRowNum());
        }
        assertThrows(IllegalArgumentException.class,()->DashboardReport.render(dto,Locale.ENGLISH,"html"));
    }
}
