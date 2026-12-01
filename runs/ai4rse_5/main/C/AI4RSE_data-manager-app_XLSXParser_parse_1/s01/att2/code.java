private ParsingResult parse(XSSFWorkbook workbook) {
  XSSFSheet sheet = workbook.getSheetAt(0);
  XSSFRow headerRow = requireHeaderRow(sheet);
  Map<String, Integer> propertyToIndex = parseHeader(headerRow);
  List<ParsingResult.Row> rows = parseRows(sheet, headerRow.getRowNum(), propertyToIndex);

  return new ParsingResult(propertyToIndex, rows);
}

private XSSFRow requireHeaderRow(XSSFSheet sheet) {
  XSSFRow headerRow = sheet.getRow(0);
  if (headerRow == null) {
    throw new ParsingException("No header row found");
  }
  return headerRow;
}

private Map<String, Integer> parseHeader(Row headerRow) {
  Map<String, Integer> propertyToIndex = new HashMap<>();

  for (Cell cell : headerRow) {
    String property = Sanitizer.headerEncoder(readCellAsString(cell));
    Integer previousIndex = propertyToIndex.putIfAbsent(property, cell.getColumnIndex());

    if (previousIndex != null) {
      throw new ParsingException("Duplicate column found: " + property);
    }
  }

  return propertyToIndex;
}

private List<ParsingResult.Row> parseRows(
    XSSFSheet sheet,
    int headerRowIndex,
    Map<String, Integer> propertyToIndex) {

  List<ParsingResult.Row> rows = new ArrayList<>();
  int rowWidth = propertyToIndex.values().stream()
      .mapToInt(Integer::intValue)
      .max()
      .orElse(-1) + 1;

  for (Row row : sheet) {
    if (row.getRowNum() <= headerRowIndex) {
      continue;
    }

    String[] rowData = readRow(row, propertyToIndex.values(), rowWidth);
    if (Sanitizer.containsInformation(rowData)) {
      rows.add(new ParsingResult.Row(Arrays.stream(rowData).toList()));
    }
  }

  return rows;
}

private String[] readRow(Row row, Iterable<Integer> columnIndexes, int rowWidth) {
  String[] rowData = new String[rowWidth];

  for (int columnIndex : columnIndexes) {
    rowData[columnIndex] = readCellAsString(row.getCell(columnIndex));
  }

  return rowData;
}