private ParsingResult parse(XSSFWorkbook workbook) {
  var sheet = workbook.getSheetAt(0);
  var header = requireHeaderRow(sheet);
  var propertyToIndex = parseHeader(header);
  var rows = parseRows(sheet, header.getRowNum(), propertyToIndex);

  return new ParsingResult(propertyToIndex, rows);
}

private XSSFRow requireHeaderRow(XSSFSheet sheet) {
  var header = sheet.getRow(0);
  if (header == null) {
    throw new ParsingException("No header row found");
  }
  return header;
}

private Map<String, Integer> parseHeader(Row header) {
  Map<String, Integer> propertyToIndex = new HashMap<>();

  for (Cell cell : header) {
    var property = Sanitizer.headerEncoder(readCellAsString(cell));
    var previousIndex = propertyToIndex.putIfAbsent(property, cell.getColumnIndex());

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

  List<ParsingResult.Row> parsedRows = new ArrayList<>();
  int rowWidth = propertyToIndex.values().stream()
      .mapToInt(Integer::intValue)
      .max()
      .orElse(-1) + 1;

  for (Row row : sheet) {
    if (row.getRowNum() <= headerRowIndex) {
      continue;
    }

    var rowData = readRow(row, propertyToIndex.values(), rowWidth);
    if (Sanitizer.containsInformation(rowData)) {
      parsedRows.add(new ParsingResult.Row(Arrays.asList(rowData)));
    }
  }

  return parsedRows;
}

private String[] readRow(Row row, Collection<Integer> columnIndexes, int rowWidth) {
  String[] rowData = new String[rowWidth];

  for (int columnIndex : columnIndexes) {
    rowData[columnIndex] = readCellAsString(row.getCell(columnIndex));
  }

  return rowData;
}