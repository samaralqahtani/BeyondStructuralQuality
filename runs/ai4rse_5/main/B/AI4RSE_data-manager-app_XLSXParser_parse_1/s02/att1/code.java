private ParsingResult parse(XSSFWorkbook workbook) {
  XSSFSheet metadataSheet = workbook.getSheetAt(0);
  XSSFRow headerRow = metadataSheet.getRow(0);

  if (headerRow == null) {
    throw new ParsingException("No header row found");
  }

  Map<String, Integer> propertyToIndex = parseHeader(headerRow);
  List<ParsingResult.Row> rows = parseRows(metadataSheet, propertyToIndex);

  return new ParsingResult(propertyToIndex, rows);
}

private Map<String, Integer> parseHeader(Row headerRow) {
  Map<String, Integer> propertyToIndex = new HashMap<>();

  for (Cell cell : headerRow) {
    String property = Sanitizer.headerEncoder(readCellAsString(cell));
    Integer existingIndex = propertyToIndex.putIfAbsent(property, cell.getColumnIndex());

    if (existingIndex != null) {
      throw new ParsingException("Duplicate column found: " + property);
    }
  }

  return propertyToIndex;
}

private List<ParsingResult.Row> parseRows(
    Sheet sheet,
    Map<String, Integer> propertyToIndex) {

  List<ParsingResult.Row> rows = new ArrayList<>();
  Iterator<Row> rowIterator = sheet.rowIterator();
  rowIterator.next();

  while (rowIterator.hasNext()) {
    addRowIfPopulated(rows, rowIterator.next(), propertyToIndex);
  }

  return rows;
}

private void addRowIfPopulated(
    List<ParsingResult.Row> rows,
    Row row,
    Map<String, Integer> propertyToIndex) {

  String[] rowData = readRow(row, propertyToIndex);

  if (Sanitizer.containsInformation(rowData)) {
    rows.add(new ParsingResult.Row(Arrays.stream(rowData).toList()));
  }
}

private String[] readRow(Row row, Map<String, Integer> propertyToIndex) {
  int columnCount = propertyToIndex.values().stream()
      .mapToInt(Integer::intValue)
      .max()
      .orElse(-1) + 1;

  String[] rowData = new String[columnCount];

  for (int columnIndex : propertyToIndex.values()) {
    rowData[columnIndex] = readCellAsString(row.getCell(columnIndex));
  }

  return rowData;
}