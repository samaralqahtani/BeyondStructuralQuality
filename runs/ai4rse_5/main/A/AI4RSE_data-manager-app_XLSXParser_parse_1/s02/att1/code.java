private ParsingResult parse(XSSFWorkbook workbook) {
  XSSFSheet metadataSheet = workbook.getSheetAt(0);
  XSSFRow headerRow = requireHeaderRow(metadataSheet);
  Map<String, Integer> propertyToIndex = parseHeader(headerRow);
  List<ParsingResult.Row> rows = parseRows(metadataSheet, propertyToIndex);

  return new ParsingResult(propertyToIndex, rows);
}

private XSSFRow requireHeaderRow(XSSFSheet sheet) {
  return Optional.ofNullable(sheet.getRow(0))
      .orElseThrow(() -> new ParsingException("No header row found"));
}

private Map<String, Integer> parseHeader(XSSFRow headerRow) {
  Map<String, Integer> propertyToIndex = new HashMap<>();

  for (Cell cell : headerRow) {
    String property = Sanitizer.headerEncoder(readCellAsString(cell));
    Integer existingIndex = propertyToIndex.putIfAbsent(
        property,
        cell.getColumnIndex()
    );

    if (existingIndex != null) {
      throw new ParsingException("Duplicate column found: " + property);
    }
  }

  return propertyToIndex;
}

private List<ParsingResult.Row> parseRows(
    XSSFSheet sheet,
    Map<String, Integer> propertyToIndex
) {
  List<ParsingResult.Row> rows = new ArrayList<>();
  Iterator<Row> rowIterator = sheet.rowIterator();
  rowIterator.next();

  while (rowIterator.hasNext()) {
    addRowIfPopulated(rowIterator.next(), propertyToIndex, rows);
  }

  return rows;
}

private void addRowIfPopulated(
    Row row,
    Map<String, Integer> propertyToIndex,
    List<ParsingResult.Row> rows
) {
  String[] rowData = new String[propertyToIndex.size()];

  for (Integer columnIndex : propertyToIndex.values()) {
    rowData[columnIndex] = readCellAsString(row.getCell(columnIndex));
  }

  if (Sanitizer.containsInformation(rowData)) {
    rows.add(new ParsingResult.Row(Arrays.stream(rowData).toList()));
  }
}