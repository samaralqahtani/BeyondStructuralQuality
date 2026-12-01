protected void initFile(String id) throws FormatException, IOException {
  super.initFile(id);

  if (checkSuffix(id, "txt")) {
    initFromCompanionTiff(id);
    return;
  }

  if (!isGroupFiles()) {
    initSingleTiff(id);
    return;
  }

  initGroupedDataset(id);
}

private void initFromCompanionTiff(String id)
  throws FormatException, IOException
{
  Location base = new Location(id).getAbsoluteFile();
  Location plate = findPlateForTextFile(base);

  String[] entries = sortedList(plate, true);
  for (String entry : entries) {
    if (!entry.startsWith("Well")) {
      continue;
    }

    Location well = new Location(plate, entry);
    for (String file : sortedList(well, true)) {
      String path = new Location(well, file).getAbsolutePath();
      if (isThisType(path) && isTiff(path)) {
        initFile(path);
        return;
      }
    }
  }

  throw new FormatException("Could not locate an appropriate TIFF file.");
}

private Location findPlateForTextFile(Location base) {
  Location parent = base.getParentFile();

  if ("Batchresults".equals(parent.getName())) {
    Location experiment = parent.getParentFile();
    String[] plates = sortedList(experiment, true);
    return new Location(experiment, plates[0]);
  }

  if ("results".equals(parent.getName())) {
    return parent.getParentFile();
  }

  return parent;
}

private void initSingleTiff(String id) throws FormatException, IOException {
  tiffs = new String[][] {{id}};
  readers = new MinimalTiffReader[][] {{new MinimalTiffReader()}};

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

private void initGroupedDataset(String id)
  throws FormatException, IOException
{
  LOGGER.info("Building list of TIFF files");

  analysisFiles = new ArrayList<AnalysisFile>();

  Location baseFile = new Location(id).getAbsoluteFile();
  Location plate = findPlateDirectory(baseFile);
  String plateName = plate.getName();
  int plateNumber = Integer.parseInt(plateName.substring(0, 3));
  Location experiment = plate.getParentFile();

  collectExperimentAnalysisFiles(experiment, plateNumber);

  List<String> wellDirectories = new ArrayList<String>();
  collectPlateFiles(plate, wellDirectories);

  int wellCount = wellDirectories.size();
  LOGGER.debug("Found {} wells.", wellCount);

  WellScanData scanData = scanWells(wellDirectories);
  populateCoreMetadata(scanData);
  populateAnalysisMetadata();
  populateMetadataStore(
    experiment, plateName, wellCount, scanData.wellNumbers);
}

private Location findPlateDirectory(Location baseFile) {
  Location plate = baseFile.getParentFile().getParentFile();

  if (!isPlateDirectoryName(plate.getName())) {
    plate = plate.getParentFile();
  }

  return plate;
}

private boolean isPlateDirectoryName(String name) {
  if (name.length() == 3) {
    return true;
  }

  return name.length() > 3 &&
    name.replaceAll("\\d", "").startsWith("-");
}

private void collectExperimentAnalysisFiles(
  Location experiment, int plateNumber)
{
  for (String directory : sortedList(experiment, true)) {
    if (!"Batchresults".equals(directory)) {
      continue;
    }

    Location batchResults = new Location(experiment, directory);
    for (String result : sortedList(batchResults, true)) {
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

private void collectPlateFiles(
  Location plate, List<String> wellDirectories)
{
  for (String name : sortedList(plate, true)) {
    Location file = new Location(plate, name);

    if (isPotentialWellDirectory(file)) {
      if (containsTiffOrSubdirectory(file)) {
        wellDirectories.add(file.getAbsolutePath());
      }
    }
    else if ("results".equals(file.getName())) {
      collectPlateAnalysisFiles(file);
    }
    else if ("Nugenesistemplate.txt".equals(file.getName())) {
      templateFile = file.getAbsolutePath();
    }
  }
}

private boolean isPotentialWellDirectory(Location file) {
  String name = file.getName();
  return name.startsWith("Well") || name.length() == 4;
}

private boolean containsTiffOrSubdirectory(Location well) {
  String[] entries = well.list(true);
  if (entries == null) {
    return false;
  }

  Arrays.sort(entries);
  for (String entry : entries) {
    Location file = new Location(well, entry);
    if (entry.toLowerCase().endsWith(".tif") || file.isDirectory()) {
      return true;
    }
  }

  return false;
}

private void collectPlateAnalysisFiles(Location resultsDirectory) {
  for (String result : sortedList(resultsDirectory, true)) {
    if (isProgramStateFile(result)) {
      continue;
    }

    AnalysisFile analysisFile = new AnalysisFile();
    analysisFile.filename =
      new Location(resultsDirectory, result).getAbsolutePath();
    analysisFile.plate = 0;

    if (result.toLowerCase().startsWith("well")) {
      analysisFile.well =
        Integer.parseInt(result.substring(4, 8)) - 1;
    }

    analysisFiles.add(analysisFile);
  }
}

private boolean isProgramStateFile(String name) {
  return name.endsWith(".sav") ||
    name.endsWith(".dsv") ||
    name.endsWith(".dat");
}

private void addAnalysisFile(
  String filename, Integer plateIndex, Integer wellIndex)
{
  AnalysisFile analysisFile = new AnalysisFile();
  analysisFile.filename = filename;

  if (plateIndex != null) {
    analysisFile.plate = plateIndex.intValue();
  }
  if (wellIndex != null) {
    analysisFile.well = wellIndex.intValue();
  }

  analysisFiles.add(analysisFile);
}

private WellScanData scanWells(List<String> wellDirectories)
  throws FormatException
{
  String[] wells =
    wellDirectories.toArray(new String[wellDirectories.size()]);
  Arrays.sort(wells);

  WellScanData data = new WellScanData(wells.length);
  readers = new MinimalTiffReader[wells.length][];
  tiffs = new String[wells.length][];

  for (int wellIndex = 0; wellIndex < wells.length; wellIndex++) {
    scanWell(wells[wellIndex], wellIndex, data);
  }

  return data;
}

private void scanWell(
  String wellPath, int wellIndex, WellScanData data)
  throws FormatException
{
  Location well = new Location(wellPath);
  data.wellNumbers[wellIndex] = parseWellNumber(well.getName());

  String[] entries = sortedList(well, true);
  List<String> tiffFiles = collectDirectTiffs(well, entries);

  if (tiffFiles.isEmpty()) {
    LOGGER.debug("No TIFFs in well directory {}", wellPath);
    collectChannelTiffs(well, entries, tiffFiles, data, wellIndex);
  }

  String[] files = tiffFiles.toArray(new String[tiffFiles.size()]);
  if (ArrayUtils.isEmpty(files)) {
    throw new FormatException(
      "Empty dataset - No tiff files were found.");
  }

  FilePattern filePattern = createFilePattern(files[0]);
  data.orders[wellIndex] = parseFilePattern(
    filePattern, data, wellIndex);

  Arrays.sort(files);
  tiffs[wellIndex] = files;
  readers[wellIndex] = createReaders(files.length);

  LOGGER.debug("Well {} has {} files.", wellIndex, files.length);
}

private int parseWellNumber(String wellName) {
  return Integer.parseInt(wellName.replaceAll("Well", "")) - 1;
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
  Location well,
  String[] entries,
  List<String> files,
  WellScanData data,
  int wellIndex)
{
  for (String entry : entries) {
    Location channelDirectory = new Location(well, entry);
    if (entry.length() != 1 || !channelDirectory.isDirectory()) {
      continue;
    }

    data.cCounts[wellIndex]++;

    for (String tiff : sortedList(channelDirectory, true)) {
      if (isTiff(tiff)) {
        files.add(
          new Location(channelDirectory, tiff).getAbsolutePath());
      }
    }
  }
}

private FilePattern createFilePattern(String firstTiffPath) {
  Location firstTiff = new Location(firstTiffPath);
  Location parent = firstTiff.getParentFile();

  String[] entries = sortedList(parent, false);
  List<String> names = new ArrayList<String>(entries.length);
  for (String entry : entries) {
    names.add(new Location(parent, entry).getName());
  }

  String pattern = FilePattern.findPattern(
    firstTiff.getName(), null,
    names.toArray(new String[names.size()]));

  return new FilePattern(pattern);
}

private String parseFilePattern(
  FilePattern pattern, WellScanData data, int wellIndex)
  throws FormatException
{
  String[] prefixes = pattern.getPrefixes();
  int[] counts = pattern.getCount();
  StringBuilder order = new StringBuilder("XY");

  for (int block = prefixes.length - 1; block >= 0; block--) {
    String prefix = normalizePatternPrefix(prefixes[block]);

    if ("z".equals(prefix)) {
      data.zCounts[wellIndex] = counts[block];
      order.append('Z');
    }
    else if ("t".equals(prefix)) {
      data.tCounts[wellIndex] = counts[block];
      order.append('T');
    }
    else if ("mode".equals(prefix)) {
      data.cCounts[wellIndex] = counts[block];
      order.append('C');
    }
    else if ("im".equals(prefix)) {
      tileRows = counts[block];
    }
    else if (prefix.length() == 0) {
      tileCols = counts[block];
    }
    else if (isNumericPrefix(prefix)) {
      parseNumericPatternBlock(
        block, counts[block], data, wellIndex, order);
    }
    else {
      throw new FormatException(
        "Unsupported block '" + prefix + "'");
    }
  }

  return order.toString();
}

private String normalizePatternPrefix(String prefix) {
  String normalized = prefix.toLowerCase();
  return normalized.substring(normalized.lastIndexOf("_") + 1);
}

private boolean isNumericPrefix(String prefix) {
  return prefix.replaceAll("\\d", "").length() == 0;
}

private void parseNumericPatternBlock(
  int block,
  int count,
  WellScanData data,
  int wellIndex,
  StringBuilder order)
{
  if (block == 3) {
    tileRows = count;
  }
  else if (block == 2) {
    tileCols = count;
  }
  else if (block == 0) {
    data.zCounts[wellIndex] = count;
    order.append('Z');
  }
  else if (block == 1) {
    data.tCounts[wellIndex] = count;
    order.append('T');
  }
}

private MinimalTiffReader[] createReaders(int count) {
  MinimalTiffReader[] wellReaders = new MinimalTiffReader[count];

  for (int i = 0; i < count; i++) {
    wellReaders[i] = new MinimalTiffReader();
  }

  return wellReaders;
}

private void populateCoreMetadata(WellScanData data)
  throws FormatException, IOException
{
  LOGGER.info("Populating core metadata");

  int seriesCount = tiffs.length;
  bpp = new int[seriesCount];

  if (readers.length == 0) {
    throw new FormatException("No wells were found.");
  }

  MinimalTiffReader referenceReader = readers[0][0];
  referenceReader.setId(tiffs[0][0]);

  tileWidth = referenceReader.getSizeX();
  tileHeight = referenceReader.getSizeY();
  tileCols = defaultToOne(tileCols);
  tileRows = defaultToOne(tileRows);

  core.clear();
  for (int series = 0; series < seriesCount; series++) {
    CoreMetadata metadata =
      createCoreMetadata(referenceReader, data, series);
    core.add(metadata);
    bpp[series] = FormatTools.getBytesPerPixel(metadata.pixelType);
  }
}

private CoreMetadata createCoreMetadata(
  MinimalTiffReader referenceReader,
  WellScanData data,
  int series)
{
  CoreMetadata metadata = new CoreMetadata();

  metadata.sizeZ = defaultToOne(data.zCounts[series]);
  metadata.sizeC = defaultToOne(data.cCounts[series]);
  metadata.sizeT = defaultToOne(data.tCounts[series]);
  metadata.sizeX = tileWidth * tileCols;
  metadata.sizeY = tileHeight * tileRows;
  metadata.pixelType = referenceReader.getPixelType();
  metadata.sizeC *= referenceReader.getSizeC();
  metadata.rgb = referenceReader.isRGB();
  metadata.littleEndian = referenceReader.isLittleEndian();
  metadata.interleaved = referenceReader.isInterleaved();
  metadata.indexed = referenceReader.isIndexed();
  metadata.falseColor = referenceReader.isFalseColor();
  metadata.dimensionOrder =
    completeDimensionOrder(data.orders[series]);

  metadata.imageCount =
    metadata.sizeZ * metadata.sizeT * data.cCounts[series];
  metadata.imageCount = defaultToOne(metadata.imageCount);

  return metadata;
}

private int defaultToOne(int value) {
  return value == 0 ? 1 : value;
}

private String completeDimensionOrder(String order) {
  StringBuilder complete = new StringBuilder(order);

  appendDimensionIfMissing(complete, 'Z');
  appendDimensionIfMissing(complete, 'C');
  appendDimensionIfMissing(complete, 'T');

  return complete.toString();
}

private void appendDimensionIfMissing(
  StringBuilder order, char dimension)
{
  if (order.indexOf(String.valueOf(dimension)) < 0) {
    order.append(dimension);
  }
}

private void populateAnalysisMetadata() throws IOException {
  LOGGER.info("Populating metadata hashtable");

  if (resultFile == null ||
    getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM)
  {
    return;
  }

  String[] columns = null;
  List<String> rows = new ArrayList<String>();
  boolean readingKeyValues = true;
  int separatorCount = 0;

  String[] lines = DataTools.readFile(resultFile).split("\n");
  for (String rawLine : lines) {
    String line = rawLine.trim();
    if (line.length() == 0) {
      continue;
    }

    if (line.startsWith("******") && line.endsWith("******")) {
      separatorCount++;
    }

    if (readingKeyValues) {
      addKeyValueMetadata(line);
    }
    else if (columns == null) {
      columns = line.split("\t");
    }
    else {
      rows.add(line);
    }

    if (separatorCount == 2) {
      readingKeyValues = false;
    }
  }

  if (columns != null) {
    addResultTableMetadata(columns, rows);
  }
}

private void addKeyValueMetadata(String line) {
  String[] values = line.split("\t");
  if (values[0].endsWith(":")) {
    values[0] = values[0].substring(0, values[0].length() - 1);
  }

  if (values.length >= 2) {
    addGlobalMeta(values[0], values[1]);
  }
}

private void addResultTableMetadata(
  String[] columns, List<String> rows)
{
  for (String row : rows) {
    String[] values = row.split("\t");

    for (int column = 3;
      column < columns.length && column < values.length;
      column++)
    {
      addGlobalMeta(
        "Plate " + values[0] + ", Well " + values[2] + " " +
          columns[column],
        values[column]);

      if ("AreaCode".equals(columns[column])) {
        String wellId = values[column].replaceAll("\\D", "");
        wellColumns = Integer.parseInt(wellId);
      }
    }
  }
}

private void populateMetadataStore(
  Location experiment,
  String plateDirectoryName,
  int wellCount,
  int[] wellNumbers)
  throws FormatException, IOException
{
  LOGGER.info("Populating MetadataStore");

  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  determineWellColumns(wellCount);
  populatePlateMetadata(store, wellCount);
  populateWellMetadata(store, wellCount, wellNumbers);

  MetadataLevel level = getMetadataOptions().getMetadataLevel();
  if (level == MetadataLevel.MINIMUM) {
    return;
  }

  populateExtendedMetadata(
    store, experiment, plateDirectoryName, wellCount);

  collectRoiFiles();

  if (level != MetadataLevel.NO_OVERLAYS) {
    populateOverlays(store);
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

  int rows = wellCount >= wellColumns ?
    wellCount / wellColumns : 1;

  store.setPlateRows(new PositiveInteger(rows), 0);
  store.setPlateColumns(new PositiveInteger(wellColumns), 0);
}

private void populateWellMetadata(
  MetadataStore store, int wellCount, int[] wellNumbers)
{
  for (int well = 0; well < wellCount; well++) {
    int wellIndex = wellNumbers[well];
    int row = wellIndex / wellColumns;
    int column = wellIndex % wellColumns;
    String rowName = FormatTools.getWellRowName(row);

    store.setWellID(
      MetadataTools.createLSID("Well", 0, well), 0, well);
    store.setWellRow(new NonNegativeInteger(row), 0, well);
    store.setWellColumn(
      new NonNegativeInteger(column), 0, well);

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
}

private void populateExtendedMetadata(
  MetadataStore store,
  Location experiment,
  String plateDirectoryName,
  int wellCount)
  throws FormatException, IOException
{
  String experimentId =
    MetadataTools.createLSID("Experiment", 0);

  store.setExperimentID(experimentId, 0);
  store.setExperimentType(
    MetadataTools.getExperimentType("Other"), 0);
  store.setExperimentDescription(experiment.getName(), 0);
  store.setPlateColumnNamingConvention(
    MetadataTools.getNamingConvention("Number"), 0);
  store.setPlateRowNamingConvention(
    MetadataTools.getNamingConvention("Letter"), 0);

  parseTemplateFile(store);

  String plateName = plateDirectoryName.substring(
    plateDirectoryName.indexOf('-') + 1);
  store.setPlateName(plateName, 0);
  store.setPlateExternalIdentifier(plateName, 0);

  String instrumentId =
    MetadataTools.createLSID("Instrument", 0);
  store.setInstrumentID(instrumentId, 0);

  for (int well = 0; well < wellCount; well++) {
    store.setImageExperimentRef(experimentId, well);
    store.setImageInstrumentRef(instrumentId, well);
  }
}

private void collectRoiFiles() {
  roiFiles = new ArrayList<AnalysisFile>();

  for (AnalysisFile analysisFile : analysisFiles) {
    String name =
      new Location(analysisFile.filename).getName();

    if (name.startsWith("Well") &&
      (name.endsWith("AllModesOverlay.tif") ||
       name.endsWith("overlay.tif")))
    {
      roiFiles.add(analysisFile);
    }
  }
}

private void populateOverlays(MetadataStore store)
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
        store, file, position, nextRoi);
    }
    else if (name.endsWith("AllModesOverlay.tif")) {
      nextRoi = populateAllModesOverlay(
        store, file, position, colors, nextRoi);
    }
    else if (name.endsWith("overlay.tif")) {
      nextRoi += parseMasks(
        store, position[0], nextRoi, file);
    }
  }
}

private int populateDetailRois(
  MetadataStore store,
  String file,
  int[] position,
  int nextRoi)
  throws FormatException, IOException
{
  String[] lines = DataTools.readFile(file).split("\n");
  int header = findDetailHeader(lines);

  if (header < 0) {
    return nextRoi;
  }

  List<String> columnNames =
    Arrays.asList(lines[header].split("\t"));

  for (int line = header + 1; line < lines.length; line++) {
    populateROI(
      columnNames,
      lines[line].split("\t"),
      position[0],
      nextRoi++,
      position[1],
      position[2],
      store);
  }

  return nextRoi;
}

private int findDetailHeader(String[] lines) {
  for (int i = 0; i < lines.length; i++) {
    if (lines[i].startsWith("Label")) {
      return i;
    }
  }

  return -1;
}

private int populateAllModesOverlay(
  MetadataStore store,
  String file,
  int[] position,
  Color[] colors,
  int nextRoi)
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
    // Channel color is optional.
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

private boolean isTiff(String path) {
  return checkSuffix(path, new String[] {"tif", "tiff"});
}

private String[] sortedList(Location directory, boolean includeHidden) {
  String[] entries = directory.list(includeHidden);
  if (entries == null) {
    return new String[0];
  }

  Arrays.sort(entries);
  return entries;
}

private static final class WellScanData {
  private final int[] zCounts;
  private final int[] cCounts;
  private final int[] tCounts;
  private final int[] wellNumbers;
  private final String[] orders;

  private WellScanData(int wellCount) {
    zCounts = new int[wellCount];
    cCounts = new int[wellCount];
    tCounts = new int[wellCount];
    wellNumbers = new int[wellCount];
    orders = new String[wellCount];
  }
}