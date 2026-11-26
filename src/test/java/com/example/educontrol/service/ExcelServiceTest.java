package com.example.educontrol.service;

import static org.junit.jupiter.api.Assertions.*;
import java.io.*;
import java.util.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class ExcelServiceTest {
    private final ExcelService service = new ExcelService(null, null);

    private List<Map<String,Object>> read(XSSFWorkbook book) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        book.write(bytes);
        return service.extrairLinhas(new ByteArrayInputStream(bytes.toByteArray()));
    }

    @Test void ignoresEmptyColumnsWithoutShiftingValues() throws Exception {
        try (var book = new XSSFWorkbook()) {
            var sheet = book.createSheet();
            var header = sheet.createRow(0);
            header.createCell(0).setCellValue(" Nome ");
            header.createCell(1).setCellValue("   ");
            header.createCell(2).setCellValue("Matrícula");
            header.createCell(3).setCellValue("Turno");
            header.createCell(20).setCellStyle(book.createCellStyle());
            var row = sheet.createRow(1);
            row.createCell(0).setCellValue("Alice");
            row.createCell(1).setCellValue("Ignorar coluna sem cabeçalho");
            row.createCell(2).setCellValue("DEMO-001");
            row.createCell(3).setCellValue("Manhã");
            assertEquals(List.of(Map.of("Nome","Alice","Matrícula","DEMO-001","Turno","Manhã")), read(book));
        }
    }

    @Test void ignoresEmptyCellsAndRowsButPreservesZeroAndFalse() throws Exception {
        try (var book = new XSSFWorkbook()) {
            var sheet = book.createSheet();
            var header = sheet.createRow(0);
            header.createCell(0).setCellValue("Nome");
            header.createCell(1).setCellValue("Telefone");
            header.createCell(2).setCellValue("Quantidade");
            header.createCell(3).setCellValue("Ativo");
            var row = sheet.createRow(1);
            row.createCell(0).setCellValue("Alice");
            row.createCell(1).setCellValue("  ");
            row.createCell(2).setCellValue(0);
            row.createCell(3).setCellValue(false);
            sheet.createRow(2).createCell(0).setCellValue("  ");
            sheet.createRow(3).createCell(10).setCellValue("Fora das colunas");
            assertEquals(List.of(Map.of("Nome","Alice","Quantidade",0.0,"Ativo",false)), read(book));
        }
    }

    @Test void rejectsDuplicateNonemptyHeaders() throws Exception {
        try (var book = new XSSFWorkbook()) {
            var header = book.createSheet().createRow(0);
            header.createCell(0).setCellValue("Nome");
            header.createCell(2).setCellValue(" Nome ");
            assertThrows(ResponseStatusException.class, () -> read(book));
        }
    }

    @Test void ignoresSheetWithNoFilledHeaders() throws Exception {
        try (var book = new XSSFWorkbook()) {
            var sheet = book.createSheet();
            sheet.createRow(0).createCell(2).setCellValue(" ");
            sheet.createRow(1).createCell(2).setCellValue("Sem cabeçalho");
            assertTrue(read(book).isEmpty());
        }
    }
}
