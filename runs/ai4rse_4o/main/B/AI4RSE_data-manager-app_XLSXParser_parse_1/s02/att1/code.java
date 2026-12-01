private ParsingResult parse(XSSFWorkbook workbook) {
    XSSFSheet metadataSheet = workbook.getSheetAt(0);
    XSSFRow headerRow = getHeaderRow(metadataSheet);

    Map<String, Integer> propertyToIndex = extractHeaderProperties(headerRow);
    List<ParsingResult.Row> rows = extractRows(metadataSheet, propertyToIndex);

    return new ParsingResult(propertyToIndex, rows);
}

private XSSFRow getHeaderRow(XSSFSheet metadataSheet) {
    return Optional.ofNullable(metadataSheet.getRow(0))
            .orElseThrow(() -> new ParsingException("No header row found"));
}

private Map<String, Integer> extractHeaderProperties(XSSFRow headerRow) {
    Map<String, Integer> propertyToIndex = new HashMap<>();
    Iterator<Cell> cellIterator = headerRow.cellIterator();

    while (cellIterator.hasNext()) {
        Cell cell = cellIterator.next();
        String cellValue = Sanitizer.headerEncoder(readCellAsString(cell));
        if (propertyToIndex.containsKey(cellValue)) {
            throw new ParsingException("Duplicate column found: " + cellValue);
        }
        propertyToIndex.put(cellValue, cell.getColumnIndex());
    }

    if (propertyToIndex.isEmpty()) {
        throw new MetadataParser.UnknownPropertiesException(
                "No properties have been found: did you provide a header row?");
    }

    return propertyToIndex;
}

private List<ParsingResult.Row> extractRows(XSSFSheet metadataSheet, Map<String, Integer> propertyToIndex) {
    List<ParsingResult.Row> rows = new ArrayList<>();
    Iterator<Row> rowIterator = metadataSheet.rowIterator();

    if (rowIterator.hasNext()) {
        rowIterator.next(); // Skip the header row
    }

    while (rowIterator.hasNext()) {
        Row row = rowIterator.next();
        String[] rowData = extractRowData(row, propertyToIndex);
        if (Sanitizer.containsInformation(rowData)) {
            rows.add(new ParsingResult.Row(Arrays.stream(rowData).toList()));
        }
    }

    return rows;
}

private String[] extractRowData(Row row, Map<String, Integer> propertyToIndex) {
    String[] rowData = new String[propertyToIndex.size()];
    for (Map.Entry<String, Integer> columnEntry : propertyToIndex.entrySet()) {
        rowData[columnEntry.getValue()] = readCellAsString(row.getCell(columnEntry.getValue()));
    }
    return rowData;
}