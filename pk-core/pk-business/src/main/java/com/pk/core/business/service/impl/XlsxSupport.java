package com.pk.core.business.service.impl;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Đọc/ghi sheet đầu tiên của file .xlsx thành bảng chuỗi (import/export sản phẩm). */
public final class XlsxSupport {

    private static final DataFormatter FORMATTER = new DataFormatter();

    private XlsxSupport() {
    }

    public static byte[] write(List<String> header, List<List<Object>> rows) throws IOException {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("products");
            writeRow(sheet.createRow(0), header);
            int rowIndex = 1;
            for (List<Object> row : rows) {
                writeRow(sheet.createRow(rowIndex++), row);
            }
            workbook.write(out);
            return out.toByteArray();
        }
    }

    public static List<List<String>> parse(byte[] bytes) throws IOException {
        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet sheet = workbook.getNumberOfSheets() > 0 ? workbook.getSheetAt(0) : null;
            if (sheet == null) {
                return List.of();
            }
            List<List<String>> table = new ArrayList<>();
            int lastRow = sheet.getLastRowNum();
            for (int r = 0; r <= lastRow; r++) {
                Row row = sheet.getRow(r);
                if (row == null) {
                    continue;
                }
                short lastCell = row.getLastCellNum();
                if (lastCell < 0) {
                    continue;
                }
                List<String> cells = new ArrayList<>(lastCell);
                boolean any = false;
                for (int c = 0; c < lastCell; c++) {
                    String value = cellText(row.getCell(c));
                    if (!value.isEmpty()) {
                        any = true;
                    }
                    cells.add(value);
                }
                if (any || r == 0) {
                    table.add(cells);
                }
            }
            return table;
        }
    }

    private static void writeRow(Row row, List<?> values) {
        for (int i = 0; i < values.size(); i++) {
            Object value = values.get(i);
            Cell cell = row.createCell(i);
            if (value == null) {
                cell.setBlank();
            } else if (value instanceof Number number) {
                cell.setCellValue(number.doubleValue());
            } else {
                cell.setCellValue(String.valueOf(value));
            }
        }
    }

    private static String cellText(Cell cell) {
        if (cell == null) {
            return "";
        }
        return FORMATTER.formatCellValue(cell).trim();
    }
}
