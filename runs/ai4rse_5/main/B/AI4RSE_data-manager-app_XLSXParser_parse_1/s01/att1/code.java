private ParsingResult parse(XSSFWorkbook workbook) {
  XSSFSheet metadataSheet = workbook.getSheetAt(0);
  XSSFRow headerRow = requireHeaderRow(metadataSheet);
  Map<String, Integer> propertyToIndex = parseHeaderColumns(headerRow);
  List<ParsingResult.Row> rows = parseDataRows(metadataSheet, propertyToIndex);

  return new ParsingResult(propertyToIndex, rows);
}

private XSSFRow requireHeaderRow(XSSFSheet sheet) {
  return Optional.ofNullable(sheet.getRow(0))
      .orElseThrow(() -> new ParsingException("No header row found"));
}

private Map<String, Integer> parseHeaderColumns(XSSFRow headerRow) {
  Map<String, Integer> propertyToIndex = new HashMap<>();

  headerRow.cellIterator().forEachRemaining(cell -> {
    String property = Sanitizer.headerEncoder(readCellAsString(cell));
    Integer previousIndex = propertyToIndex.putIfAbsent(property, cell.getColumnIndex());

    if (previousIndex != null) {
      throw new ParsingException("Duplicate column found: " + property);
    }
  });

  return propertyToIndex;
}

private List<ParsingResult.Row> parseDataRows(
    XSSFSheet sheet,
    Map<String, Integer> propertyToIndex
) {
  List<ParsingResult.Row> rows = new ArrayList<>();
  int rowWidth = propertyToIndex.values().stream()
      .mapToInt(Integer::intValue)
      .max()
      .orElse(-1) + 1;

  Iterator<Row> rowIterator = sheet.rowIterator();
  rowIterator.next();

  rowIterator.forEachRemaining(row ->
      addRowIfPopulated(rows, row, propertyToIndex, rowWidth));

  return rows;
}

private void addRowIfPopulated(
    List<ParsingResult.Row> rows,
    Row row,
    Map<String, Integer> propertyToIndex,
    int rowWidth
) {
  String[] rowData = new String[rowWidth];

  propertyToIndex.values().forEach(columnIndex ->
      rowData[columnIndex] = readCellAsString(row.getCell(columnIndex)));

  if (Sanitizer.containsInformation(rowData)) {
    rows.add(new ParsingResult.Row(Arrays.stream(rowData).toList()));
  }
}