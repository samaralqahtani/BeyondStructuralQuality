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

  headerRow.cellIterator().forEachRemaining(cell -> {
    String property = Sanitizer.headerEncoder(readCellAsString(cell));
    Integer previousIndex = propertyToIndex.putIfAbsent(
        property,
        cell.getColumnIndex()
    );

    if (previousIndex != null) {
      throw new ParsingException("Duplicate column found: " + property);
    }
  });

  return propertyToIndex;
}

private List<ParsingResult.Row> parseRows(
    XSSFSheet sheet,
    Map<String, Integer> propertyToIndex
) {
  List<ParsingResult.Row> parsedRows = new ArrayList<>();
  Iterator<Row> rows = sheet.rowIterator();
  rows.next();

  int rowWidth = propertyToIndex.values().stream()
      .mapToInt(Integer::intValue)
      .max()
      .orElse(-1) + 1;

  rows.forEachRemaining(row -> addRowIfPopulated(
      row,
      propertyToIndex,
      rowWidth,
      parsedRows
  ));

  return parsedRows;
}

private void addRowIfPopulated(
    Row row,
    Map<String, Integer> propertyToIndex,
    int rowWidth,
    List<ParsingResult.Row> parsedRows
) {
  String[] rowData = new String[rowWidth];

  for (int columnIndex : propertyToIndex.values()) {
    rowData[columnIndex] = readCellAsString(row.getCell(columnIndex));
  }

  if (Sanitizer.containsInformation(rowData)) {
    parsedRows.add(new ParsingResult.Row(Arrays.stream(rowData).toList()));
  }
}