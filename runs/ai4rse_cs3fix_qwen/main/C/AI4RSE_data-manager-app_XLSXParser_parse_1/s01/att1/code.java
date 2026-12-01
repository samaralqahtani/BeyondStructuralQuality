private ParsingResult parse(XSSFWorkbook workbook) {
    XSSFSheet metadataSheet = workbook.getSheetAt(0);
    XSSFRow headerRow = getHeaderRow(metadataSheet);
    
    Map<String, Integer> propertyToIndex = buildPropertyIndex(headerRow);
    List<ParsingResult.Row> rows = buildRows(metadataSheet, propertyToIndex);
    
    return new ParsingResult(propertyToIndex, rows);
}

private XSSFRow getHeaderRow(XSSFSheet metadataSheet) {
    XSSFRow headerRow = Optional.ofNullable(metadataSheet.getRow(0))
        .orElseThrow(() -> new ParsingException("No header row found"));
    
    if (isNull(headerRow)) {
        throw new MetadataParser.UnknownPropertiesException(
            "No properties have been found: did you provide a header row?");
    }
    
    return headerRow;
}

private Map<String, Integer> buildPropertyIndex(Row headerRow) {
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
    
    return propertyToIndex;
}

private List<ParsingResult.Row> buildRows(XSSFSheet metadataSheet, Map<String, Integer> propertyToIndex) {
    List<ParsingResult.Row> rows = new ArrayList<>();
    
    Iterator<Row> rowIterator = metadataSheet.rowIterator();
    rowIterator.next(); // skip header row
    
    while (rowIterator.hasNext()) {
        Row row = rowIterator.next();
        String[] rowData = createRowData(row, propertyToIndex);
        
        if (Sanitizer.containsInformation(rowData)) {
            rows.add(new ParsingResult.Row(Arrays.stream(rowData).toList()));
        }
    }
    
    return rows;
}

private String[] createRowData(Row row, Map<String, Integer> propertyToIndex) {
    String[] rowData = new String[propertyToIndex.size()];
    
    for (Map.Entry<String, Integer> columnEntry : propertyToIndex.entrySet()) {
        int columnIndex = columnEntry.getValue();
        rowData[columnIndex] = readCellAsString(row.getCell(columnIndex));
    }
    
    return rowData;
}