private ParsingResult parse(XSSFWorkbook workbook) {
  XSSFSheet metadataSheet = workbook.getSheetAt(0);
  XSSFRow headerRow = Optional.ofNullable(metadataSheet.getRow(0))
      .orElseThrow(() -> new ParsingException("No header row found"));

  Map<String, Integer> propertyToIndex = parseHeader(headerRow);
  List<ParsingResult.Row> rows = parseRows(metadataSheet, propertyToIndex);

  return new ParsingResult(propertyToIndex, rows);
}

private Map<String, Integer> parseHeader(XSSFRow headerRow) {
  Map<String, Integer> propertyToIndex = new HashMap<>();

  headerRow.forEach(cell -> {
    String property = Sanitizer.headerEncoder(readCellAsString(cell));
    Integer existingIndex = propertyToIndex.putIfAbsent(property, cell.getColumnIndex());

    if (existingIndex != null) {
      throw new ParsingException("Duplicate column found: " + property);
    }
  });

  return propertyToIndex;
}

private List<ParsingResult.Row> parseRows(
    XSSFSheet metadataSheet,
    Map<String, Integer> propertyToIndex) {

  List<ParsingResult.Row> rows = new ArrayList<>();
  int rowWidth = propertyToIndex.values().stream()
      .mapToInt(Integer::intValue)
      .max()
      .orElse(-1) + 1;

  Iterator<Row> rowIterator = metadataSheet.rowIterator();
  rowIterator.next();
  rowIterator.forEachRemaining(row ->
      addRowIfPopulated(rows, row, propertyToIndex, rowWidth));

  return rows;
}

private void addRowIfPopulated(
    List<ParsingResult.Row> rows,
    Row row,
    Map<String, Integer> propertyToIndex,
    int rowWidth) {

  String[] rowData = new String[rowWidth];

  propertyToIndex.values().forEach(columnIndex ->
      rowData[columnIndex] = readCellAsString(row.getCell(columnIndex)));

  if (Sanitizer.containsInformation(rowData)) {
    rows.add(new ParsingResult.Row(Arrays.stream(rowData).toList()));
  }
}