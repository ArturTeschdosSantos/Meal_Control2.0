package com.example.educontrol.service;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.example.educontrol.Entities.ImportacaoExcel;
import com.example.educontrol.repositories.ExcelRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Service
public class ExcelService {
    private final JsonMapper objectMapper;
    private final ExcelRepository repository;

    public ExcelService(JsonMapper objectMapper, ExcelRepository repository) {
        this.objectMapper = objectMapper;
        this.repository = repository;
    }

    public ImportacaoExcel importar(MultipartFile arquivo) throws IOException {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O arquivo Excel e obrigatorio");
        }
        try (InputStream input = arquivo.getInputStream()) {
            ImportacaoExcel entidade = new ImportacaoExcel();
            entidade.setNomeArquivo(arquivo.getOriginalFilename());
            entidade.setDadosJson(excelParaJson(input));
            return repository.save(entidade);
        } catch (org.apache.poi.openxml4j.exceptions.NotOfficeXmlFileException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Arquivo invalido: envie uma planilha Excel no formato .xlsx", exception);
        }
    }

    public String excelParaJson(InputStream inputStream) throws IOException {
        try {
            return objectMapper.writeValueAsString(extrairLinhas(inputStream));
        } catch (JacksonException exception) {
            throw new IOException("Nao foi possivel converter a planilha para JSON", exception);
        }
    }

    public List<Map<String, Object>> extrairLinhas(InputStream inputStream) throws IOException {
        return extrairLinhas(inputStream, header -> true);
    }

    public List<Map<String, Object>> extrairLinhas(InputStream inputStream,
            java.util.function.Predicate<String> includeColumn) throws IOException {
        try (Workbook workbook = new XSSFWorkbook(inputStream)) {
            if (workbook.getNumberOfSheets() == 0) return List.of();
            Sheet sheet = workbook.getSheetAt(0);
            Iterator<Row> linhas = sheet.iterator();
            if (!linhas.hasNext()) return List.of();

            Row header = linhas.next();
            int lastColumn = header.getLastCellNum();
            if (lastColumn <= 0) return List.of();
            Map<Integer, String> cabecalhos = new LinkedHashMap<>();
            for (int i = 0; i < lastColumn; i++) {
                String nome = String.valueOf(valorDaCelula(header.getCell(i))).strip();
                if (nome.isBlank() || !includeColumn.test(nome)) {
                    continue;
                }
                if (cabecalhos.containsValue(nome)) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Cabecalho duplicado na planilha: " + nome);
                }
                cabecalhos.put(i, nome);
            }

            List<Map<String, Object>> resultado = new ArrayList<>();
            while (linhas.hasNext()) {
                Row row = linhas.next();
                Map<String, Object> item = new LinkedHashMap<>();
                boolean hasData = false;
                for (Map.Entry<Integer, String> coluna : cabecalhos.entrySet()) {
                    Object value = valorDaCelula(row.getCell(coluna.getKey(), Row.MissingCellPolicy.RETURN_BLANK_AS_NULL));
                    if (value instanceof String text && text.isBlank()) continue;
                    hasData = true;
                    item.put(coluna.getValue(), value);
                }
                if (hasData) resultado.add(item);
            }
            return resultado;
        }
    }

    private Object valorDaCelula(Cell cell) {
        if (cell == null) return "";
        CellType tipo = cell.getCellType() == CellType.FORMULA
                ? cell.getCachedFormulaResultType() : cell.getCellType();
        return switch (tipo) {
            case STRING -> cell.getStringCellValue();
            case BOOLEAN -> cell.getBooleanCellValue();
            case NUMERIC -> DateUtil.isCellDateFormatted(cell)
                    ? cell.getLocalDateTimeCellValue().toString() : cell.getNumericCellValue();
            default -> "";
        };
    }
}
