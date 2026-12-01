protected void initFile(String id) throws FormatException, IOException {
  super.initFile(id);

  if (checkSuffix(id, "txt")) {
    initFromTextFile(id);
    return;
  }

  if (!isGroupFiles()) {
    initSingleFile(id);
    return;
  }

  initGroupedFile(id);
}

private void initFromTextFile(String id)
  throws FormatException, IOException
{
  Location base = new Location(id).getAbsoluteFile();
  Location plate = findPlateForTextFile(base);

  for (String entry : sortedEntries(plate, true)) {
    if (!entry.startsWith("Well")) {
      continue;
    }

    Location well = new Location(plate, entry);
    for (String filename : sortedEntries(well, true)) {
      String path = new Location(well, filename).getAbsolutePath();
      if (isThisType(path) &&
        checkSuffix(path, new String[] {"tif", "tiff"}))
      {
        initFile(path);
        return;
      }
    }
  }

  throw new FormatException(
    "Could not locate an appropriate TIFF file.");
}

private Location findPlateForTextFile(Location base) {
  Location parent = base.getParentFile();

  if ("Batchresults".equals(parent.getName())) {
    Location experiment = parent.getParentFile();
    String[] plates = sortedEntries(experiment, true);
    return new Location(experiment, plates[0]);
  }

  if ("results".equals(parent.getName())) {
    return parent.getParentFile();
  }
  return parent;
}

private void initSingleFile(String id)
  throws FormatException, IOException
{
  tiffs = new String[][] {{id}};
  readers = new MinimalTiffReader[1][1];
  readers[0][0] = new MinimalTiffReader();

  TiffReader reader = new TiffReader();
  try {
    reader.setMetadataStore(getMetadataStore());
    reader.setId(id);

    core = new ArrayList<CoreMetadata>(reader.getCoreMetadataList());
    metadataStore = reader.getMetadataStore();

    for (Map.Entry<String, Object> entry :
      reader.getGlobalMetadata().entrySet())
    {
      addGlobalMeta(entry.getKey(), entry.getValue());
    }
  }
  finally {
    reader.close();
  }

  tileRows = 1;
  tileCols = 1;
}

private void initGroupedFile(String id)
  throws FormatException, IOException
{
  analysisFiles = new ArrayList<AnalysisFile>();

  LOGGER.info("Building list of TIFF files");

  Location plate = findPlateDirectory(id);
  String plateName = plate.getName();
  int plateNumber = Integer.parseInt(plateName.substring(0, 3));
  Location experiment = plate.getParentFile();

  collectBatchResults(experiment, plateNumber);
  List<String> wellDirectories = collectPlateEntries(plate);
  int wellCount = wellDirectories.size();

  LOGGER.debug("Found {} wells.", wellCount);

  int[] zCounts = new int[wellCount];
  int[] cCounts = new int[wellCount];
  int[] tCounts = new int[wellCount];
  String[] dimensionOrders = new String[wellCount];

  initializeWells(
    wellDirectories, zCounts, cCounts, tCounts, dimensionOrders);
  populateCoreMetadata(zCounts, cCounts, tCounts, dimensionOrders);
  populateResultMetadata();

  LOGGER.info("Populating MetadataStore");

  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  determineWellColumns(wellCount);
  populatePlateMetadata(store, wellCount);

  MetadataLevel level = getMetadataOptions().getMetadataLevel();
  if (level != MetadataLevel.MINIMUM) {
    populateExtendedMetadata(
      store, experiment, plateName, wellCount, level);
  }
}

private Location findPlateDirectory(String id) {
  Location baseFile = new Location(id).getAbsoluteFile();
  Location plate = baseFile.getParentFile().getParentFile();

  if (!isPlateDirectoryName(plate.getName())) {
    plate = plate.getParentFile();
  }
  return plate;
}

private boolean isPlateDirectoryName(String name) {
  return name.length() == 3 ||
    (name.length() > 3 &&
      name.replaceAll("\\d", "").startsWith("-"));
}

private void collectBatchResults(
  Location experiment, int plateNumber)
{
  for (String directory : sortedEntries(experiment, true)) {
    if (!"Batchresults".equals(directory)) {
      continue;
    }

    Location batchResults = new Location(experiment, directory);
    for (String result : sortedEntries(batchResults, true)) {
      Location file = new Location(batchResults, result);

      if (result.startsWith("NEO_Results")) {
        resultFile = file.getAbsolutePath();
        addAnalysisFile(resultFile, null, null);
      }
      else if (result.startsWith("NEO_PlateOutput_")) {
        int resultPlate = Integer.parseInt(result.substring(16, 19));
        if (resultPlate == plateNumber) {
          addAnalysisFile(file.getAbsolutePath(), 0, null);
        }
      }
    }
  }
}

private List<String> collectPlateEntries(Location plate) {
  List<String> wellDirectories = new ArrayList<String>();

  for (String entry : sortedEntries(plate, true)) {
    Location file = new Location(plate, entry);
    String name = file.getName();

    if (isWellDirectoryName(name)) {
      if (containsTiffOrDirectory(file)) {
        wellDirectories.add(file.getAbsolutePath());
      }
    }
    else if ("results".equals(name)) {
      collectPlateResults(file);
    }
    else if ("Nugenesistemplate.txt".equals(name)) {
      templateFile = file.getAbsolutePath();
    }
  }

  return wellDirectories;
}

private boolean isWellDirectoryName(String name) {
  return name.startsWith("Well") || name.length() == 4;
}

private boolean containsTiffOrDirectory(Location directory) {
  String[] entries = directory.list(true);
  if (entries == null) {
    return false;
  }

  Arrays.sort(entries);
  for (String entry : entries) {
    if (entry.toLowerCase().endsWith(".tif") ||
      new Location(directory, entry).isDirectory())
    {
      return true;
    }
  }
  return false;
}

private void collectPlateResults(Location resultsDirectory) {
  for (String result : sortedEntries(resultsDirectory, true)) {
    if (isProgramStateFile(result)) {
      continue;
    }

    Location file = new Location(resultsDirectory, result);
    Integer well = null;

    if (result.toLowerCase().startsWith("well")) {
      well = Integer.valueOf(
        Integer.parseInt(result.substring(4, 8)) - 1);
    }

    addAnalysisFile(file.getAbsolutePath(), Integer.valueOf(0), well);
  }
}

private boolean isProgramStateFile(String filename) {
  return filename.endsWith(".sav") ||
    filename.endsWith(".dsv") ||
    filename.endsWith(".dat");
}

private void addAnalysisFile(
  String filename, Integer plate, Integer well)
{
  AnalysisFile analysisFile = new AnalysisFile();
  analysisFile.filename = filename;

  if (plate != null) {
    analysisFile.plate = plate.intValue();
  }
  if (well != null) {
    analysisFile.well = well.intValue();
  }

  analysisFiles.add(analysisFile);
}

private void initializeWells(
  List<String> wellDirectories, int[] zCounts, int[] cCounts,
  int[] tCounts, String[] dimensionOrders)
  throws FormatException
{
  int wellCount = wellDirectories.size();

  readers = new MinimalTiffReader[wellCount][];
  tiffs = new String[wellCount][];
  wellNumber = new int[wellCount];

  String[] wells = wellDirectories.toArray(new String[wellCount]);
  Arrays.sort(wells);

  for (int well = 0; well < wells.length; well++) {
    initializeWell(
      wells[well], well, zCounts, cCounts, tCounts,
      dimensionOrders);
  }
}

private void initializeWell(
  String wellPath, int wellIndex, int[] zCounts, int[] cCounts,
  int[] tCounts, String[] dimensionOrders)
  throws FormatException
{
  Location well = new Location(wellPath);
  String wellName = well.getName().replaceAll("Well", "");
  wellNumber[wellIndex] = Integer.parseInt(wellName) - 1;

  String[] entries = sortedEntries(well, true);
  List<String> files = collectDirectTiffs(well, entries);

  if (files.isEmpty()) {
    LOGGER.debug("No TIFFs in well directory {}", wellPath);
    collectChannelTiffs(well, entries, files, cCounts, wellIndex);
  }

  String[] wellTiffs = files.toArray(new String[0]);
  if (ArrayUtils.isEmpty(wellTiffs)) {
    throw new FormatException(
      "Empty dataset - No tiff files were found.");
  }

  analyzeFilePattern(
    wellTiffs[0], wellIndex, zCounts, cCounts, tCounts,
    dimensionOrders);

  Arrays.sort(wellTiffs);
  tiffs[wellIndex] = wellTiffs;
  readers[wellIndex] = createMinimalReaders(wellTiffs.length);

  LOGGER.debug(
    "Well {} has {} files.", wellIndex, wellTiffs.length);
}

private List<String> collectDirectTiffs(
  Location directory, String[] entries)
{
  List<String> files = new ArrayList<String>();

  for (String entry : entries) {
    if (isTiff(entry)) {
      files.add(new Location(directory, entry).getAbsolutePath());
    }
  }

  return files;
}

private void collectChannelTiffs(
  Location well, String[] entries, List<String> files,
  int[] cCounts, int wellIndex)
{
  for (String entry : entries) {
    Location channel = new Location(well, entry);
    if (entry.length() != 1 || !channel.isDirectory()) {
      continue;
    }

    cCounts[wellIndex]++;

    for (String filename : sortedEntries(channel, true)) {
      if (isTiff(filename)) {
        files.add(new Location(channel, filename).getAbsolutePath());
      }
    }
  }
}

private boolean isTiff(String filename) {
  String lowerCaseName = filename.toLowerCase();
  return lowerCaseName.endsWith(".tif") ||
    lowerCaseName.endsWith(".tiff");
}

private MinimalTiffReader[] createMinimalReaders(int count) {
  MinimalTiffReader[] result = new MinimalTiffReader[count];

  for (int index = 0; index < count; index++) {
    result[index] = new MinimalTiffReader();
  }
  return result;
}

private void analyzeFilePattern(
  String firstTiffPath, int wellIndex, int[] zCounts,
  int[] cCounts, int[] tCounts, String[] dimensionOrders)
  throws FormatException
{
  Location firstTiff = new Location(firstTiffPath);
  Location parent = firstTiff.getParentFile();
  String[] allFiles = sortedEntries(parent, false);

  List<String> names = new ArrayList<String>();
  for (String filename : allFiles) {
    names.add(new Location(parent, filename).getName());
  }

  String pattern = FilePattern.findPattern(
    firstTiff.getName(), null,
    names.toArray(new String[names.size()]));
  FilePattern filePattern = new FilePattern(pattern);

  String[] blocks = filePattern.getPrefixes();
  int[] counts = filePattern.getCount();
  dimensionOrders[wellIndex] = "XY";

  for (int blockIndex = blocks.length - 1;
    blockIndex >= 0; blockIndex--)
  {
    String block = normalizePatternBlock(blocks[blockIndex]);
    applyPatternBlock(
      block, blockIndex, counts[blockIndex], wellIndex,
      zCounts, cCounts, tCounts, dimensionOrders);
  }
}

private String normalizePatternBlock(String block) {
  String normalized = block.toLowerCase();
  return normalized.substring(normalized.lastIndexOf('_') + 1);
}

private void applyPatternBlock(
  String block, int blockIndex, int count, int wellIndex,
  int[] zCounts, int[] cCounts, int[] tCounts,
  String[] dimensionOrders)
  throws FormatException
{
  if ("z".equals(block)) {
    setDimension(zCounts, dimensionOrders, wellIndex, count, 'Z');
    return;
  }
  if ("t".equals(block)) {
    setDimension(tCounts, dimensionOrders, wellIndex, count, 'T');
    return;
  }
  if ("mode".equals(block)) {
    setDimension(cCounts, dimensionOrders, wellIndex, count, 'C');
    return;
  }
  if ("im".equals(block)) {
    tileRows = count;
    return;
  }
  if (block.length() == 0) {
    tileCols = count;
    return;
  }
  if (isNumeric(block)) {
    applyNumericPatternBlock(
      blockIndex, count, wellIndex, zCounts, tCounts,
      dimensionOrders);
    return;
  }

  throw new FormatException("Unsupported block '" + block + "'");
}

private void setDimension(
  int[] counts, String[] dimensionOrders, int wellIndex,
  int count, char dimension)
{
  counts[wellIndex] = count;
  dimensionOrders[wellIndex] =
    dimensionOrders[wellIndex] + dimension;
}

private boolean isNumeric(String value) {
  return value.replaceAll("\\d", "").length() == 0;
}

private void applyNumericPatternBlock(
  int blockIndex, int count, int wellIndex, int[] zCounts,
  int[] tCounts, String[] dimensionOrders)
{
  if (blockIndex == 3) {
    tileRows = count;
  }
  else if (blockIndex == 2) {
    tileCols = count;
  }
  else if (blockIndex == 0) {
    setDimension(
      zCounts, dimensionOrders, wellIndex, count, 'Z');
  }
  else if (blockIndex == 1) {
    setDimension(
      tCounts, dimensionOrders, wellIndex, count, 'T');
  }
}

private void populateCoreMetadata(
  int[] zCounts, int[] cCounts, int[] tCounts,
  String[] dimensionOrders)
  throws FormatException, IOException
{
  LOGGER.info("Populating core metadata");

  int seriesCount = tiffs.length;
  bpp = new int[seriesCount];

  if (readers.length == 0) {
    throw new FormatException("No wells were found.");
  }

  MinimalTiffReader reference = readers[0][0];
  reference.setId(tiffs[0][0]);

  tileWidth = reference.getSizeX();
  tileHeight = reference.getSizeY();
  tileCols = defaultToOne(tileCols);
  tileRows = defaultToOne(tileRows);

  core.clear();
  for (int series = 0; series < seriesCount; series++) {
    CoreMetadata metadata = createCoreMetadata(
      reference, series, zCounts, cCounts, tCounts,
      dimensionOrders);
    core.add(metadata);
    bpp[series] = FormatTools.getBytesPerPixel(metadata.pixelType);
  }
}

private CoreMetadata createCoreMetadata(
  MinimalTiffReader reference, int series, int[] zCounts,
  int[] cCounts, int[] tCounts, String[] dimensionOrders)
{
  CoreMetadata metadata = new CoreMetadata();

  metadata.sizeZ = defaultToOne(zCounts[series]);
  metadata.sizeC = defaultToOne(cCounts[series]);
  metadata.sizeT = defaultToOne(tCounts[series]);
  metadata.sizeX = tileWidth * tileCols;
  metadata.sizeY = tileHeight * tileRows;
  metadata.pixelType = reference.getPixelType();
  metadata.sizeC *= reference.getSizeC();
  metadata.rgb = reference.isRGB();
  metadata.littleEndian = reference.isLittleEndian();
  metadata.interleaved = reference.isInterleaved();
  metadata.indexed = reference.isIndexed();
  metadata.falseColor = reference.isFalseColor();
  metadata.dimensionOrder =
    completeDimensionOrder(dimensionOrders[series]);

  metadata.imageCount =
    metadata.sizeZ * metadata.sizeT * cCounts[series];
  if (metadata.imageCount == 0) {
    metadata.imageCount = 1;
  }

  return metadata;
}

private int defaultToOne(int value) {
  return value == 0 ? 1 : value;
}

private String completeDimensionOrder(String order) {
  StringBuilder completeOrder = new StringBuilder(order);
  appendDimensionIfMissing(completeOrder, 'Z');
  appendDimensionIfMissing(completeOrder, 'C');
  appendDimensionIfMissing(completeOrder, 'T');
  return completeOrder.toString();
}

private void appendDimensionIfMissing(
  StringBuilder order, char dimension)
{
  if (order.indexOf(String.valueOf(dimension)) < 0) {
    order.append(dimension);
  }
}

private void populateResultMetadata() throws IOException {
  LOGGER.info("Populating metadata hashtable");

  if (resultFile == null ||
    getMetadataOptions().getMetadataLevel() ==
      MetadataLevel.MINIMUM)
  {
    return;
  }

  String[] lines = DataTools.readFile(resultFile).split("\n");
  List<String> rows = new ArrayList<String>();
  String[] columns = parseResultHeader(lines, rows);

  if (columns != null) {
    populateResultRows(columns, rows);
  }
}

private String[] parseResultHeader(
  String[] lines, List<String> rows)
{
  String[] columns = null;
  boolean keyValueSection = true;
  int separatorCount = 0;

  for (String rawLine : lines) {
    String line = rawLine.trim();
    if (line.length() == 0) {
      continue;
    }

    if (line.startsWith("******") &&
      line.endsWith("******"))
    {
      separatorCount++;
    }

    if (keyValueSection) {
      addResultKeyValue(line);
    }
    else if (columns == null) {
      columns = line.split("\t");
    }
    else {
      rows.add(line);
    }

    if (separatorCount == 2) {
      keyValueSection = false;
    }
  }

  return columns;
}

private void addResultKeyValue(String line) {
  String[] values = line.split("\t");

  if (values[0].endsWith(":")) {
    values[0] = values[0].substring(0, values[0].length() - 1);
  }
  if (values.length >= 2) {
    addGlobalMeta(values[0], values[1]);
  }
}

private void populateResultRows(
  String[] columns, List<String> rows)
{
  for (String row : rows) {
    String[] values = row.split("\t");

    for (int column = 3; column < columns.length; column++) {
      addGlobalMeta(
        "Plate " + values[0] + ", Well " + values[2] + " " +
          columns[column],
        values[column]);

      if ("AreaCode".equals(columns[column])) {
        wellColumns = Integer.parseInt(
          values[column].replaceAll("\\D", ""));
      }
    }
  }
}

private void determineWellColumns(int wellCount) {
  if (wellColumns != 0) {
    return;
  }

  if (wellCount == 96) {
    wellColumns = 12;
  }
  else if (wellCount == 384) {
    wellColumns = 24;
  }
  else {
    LOGGER.warn("Could not determine the plate dimensions.");
    wellColumns = 24;
  }
}

private void populatePlateMetadata(
  MetadataStore store, int wellCount)
{
  store.setPlateID(MetadataTools.createLSID("Plate", 0), 0);

  String acquisitionId =
    MetadataTools.createLSID("PlateAcquisition", 0, 0);
  store.setPlateAcquisitionID(acquisitionId, 0, 0);
  store.setPlateAcquisitionMaximumFieldCount(
    new PositiveInteger(1), 0, 0);

  int rowCount =
    wellCount >= wellColumns ? wellCount / wellColumns : 1;
  store.setPlateRows(new PositiveInteger(rowCount), 0);
  store.setPlateColumns(new PositiveInteger(wellColumns), 0);

  for (int well = 0; well < wellCount; well++) {
    populateWellMetadata(store, well);
  }
}

private void populateWellMetadata(
  MetadataStore store, int well)
{
  int logicalIndex = wellNumber[well];
  int row = logicalIndex / wellColumns;
  int column = logicalIndex % wellColumns;
  String rowName = FormatTools.getWellRowName(row);

  store.setWellID(
    MetadataTools.createLSID("Well", 0, well), 0, well);
  store.setWellRow(new NonNegativeInteger(row), 0, well);
  store.setWellColumn(new NonNegativeInteger(column), 0, well);

  String imageId = MetadataTools.createLSID("Image", well);
  String sampleId =
    MetadataTools.createLSID("WellSample", 0, well, 0);

  store.setWellSampleID(sampleId, 0, well, 0);
  store.setWellSampleIndex(
    new NonNegativeInteger(well), 0, well, 0);
  store.setImageID(imageId, well);
  store.setImageName(
    "Well " + rowName + (column + 1), well);
  store.setWellSampleImageRef(imageId, 0, well, 0);
  store.setPlateAcquisitionWellSampleRef(
    sampleId, 0, 0, well);
}

private void populateExtendedMetadata(
  MetadataStore store, Location experiment, String originalPlateName,
  int wellCount, MetadataLevel level)
  throws FormatException, IOException
{
  String experimentId = MetadataTools.createLSID("Experiment", 0);

  store.setExperimentID(experimentId, 0);
  store.setExperimentType(
    MetadataTools.getExperimentType("Other"), 0);
  store.setExperimentDescription(experiment.getName(), 0);
  store.setPlateColumnNamingConvention(
    MetadataTools.getNamingConvention("Number"), 0);
  store.setPlateRowNamingConvention(
    MetadataTools.getNamingConvention("Letter"), 0);

  parseTemplateFile(store);

  String plateName = originalPlateName.substring(
    originalPlateName.indexOf('-') + 1);
  store.setPlateName(plateName, 0);
  store.setPlateExternalIdentifier(plateName, 0);

  populateInstrumentMetadata(store, experimentId, wellCount);
  collectRoiFiles();

  if (level != MetadataLevel.NO_OVERLAYS) {
    populateOverlayMetadata(store);
  }
}

private void populateInstrumentMetadata(
  MetadataStore store, String experimentId, int wellCount)
{
  String instrumentId = MetadataTools.createLSID("Instrument", 0);

  for (int well = 0; well < wellCount; well++) {
    store.setImageExperimentRef(experimentId, well);
    store.setInstrumentID(instrumentId, 0);
    store.setImageInstrumentRef(instrumentId, well);
  }
}

private void collectRoiFiles() {
  roiFiles = new ArrayList<AnalysisFile>();

  for (AnalysisFile analysisFile : analysisFiles) {
    String name = new Location(analysisFile.filename).getName();

    if (name.startsWith("Well") &&
      (name.endsWith("AllModesOverlay.tif") ||
        name.endsWith("overlay.tif")))
    {
      roiFiles.add(analysisFile);
    }
  }
}

private void populateOverlayMetadata(MetadataStore store)
  throws FormatException, IOException
{
  Color[] colors = new Color[getSizeC()];
  int nextRoi = 0;

  for (AnalysisFile analysisFile : analysisFiles) {
    String file = analysisFile.filename;
    String name = new Location(file).getName();

    if (!name.startsWith("Well")) {
      continue;
    }

    int[] position = getPositionFromFile(file);

    if (name.endsWith("detail.txt")) {
      nextRoi = populateDetailRois(
        file, position, nextRoi, store);
    }
    else if (name.endsWith("AllModesOverlay.tif")) {
      nextRoi = populateAllModesOverlay(
        file, position, colors, nextRoi, store);
    }
    else if (name.endsWith("overlay.tif")) {
      nextRoi += parseMasks(
        store, position[0], nextRoi, file);
    }
  }
}

private int populateDetailRois(
  String file, int[] position, int nextRoi,
  MetadataStore store) throws IOException
{
  String[] lines = DataTools.readFile(file).split("\n");
  int header = findDetailHeader(lines);

  if (header >= lines.length) {
    return nextRoi;
  }

  List<String> columns =
    Arrays.asList(lines[header].split("\t"));

  for (int row = header + 1; row < lines.length; row++) {
    populateROI(
      columns, lines[row].split("\t"), position[0],
      nextRoi++, position[1], position[2], store);
  }

  return nextRoi;
}

private int findDetailHeader(String[] lines) {
  int header = 0;

  while (header < lines.length &&
    !lines[header].startsWith("Label"))
  {
    header++;
  }
  return header;
}

private int populateAllModesOverlay(
  String file, int[] position, Color[] colors, int nextRoi,
  MetadataStore store)
  throws FormatException, IOException
{
  int channel = position[3];
  if (colors[channel] != null) {
    return nextRoi;
  }

  try {
    colors[channel] = getChannelColorFromFile(file);
  }
  catch (IOException e) {
    colors[channel] = null;
  }

  if (colors[channel] == null) {
    return nextRoi;
  }

  for (int series = 0; series < getSeriesCount(); series++) {
    store.setChannelColor(colors[channel], series, channel);
  }

  if (channel == 0) {
    nextRoi += parseMasks(
      store, position[0], nextRoi, file);
  }

  return nextRoi;
}

private String[] sortedEntries(
  Location location, boolean includeHidden)
{
  String[] entries =
    includeHidden ? location.list(true) : location.list();

  if (entries == null) {
    return new String[0];
  }

  Arrays.sort(entries);
  return entries;
}