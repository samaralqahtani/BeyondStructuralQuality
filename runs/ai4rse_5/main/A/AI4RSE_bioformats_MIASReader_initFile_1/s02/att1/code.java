protected void initFile(String id) throws FormatException, IOException {
  super.initFile(id);

  if (checkSuffix(id, "txt")) {
    initFile(findRepresentativeTiff(id));
    return;
  }

  if (!isGroupFiles()) {
    initializeSingleFile(id);
    return;
  }

  initializeGroupedFiles(id);
}

private String findRepresentativeTiff(String id) throws FormatException {
  Location base = new Location(id).getAbsoluteFile();
  Location plate = findPlateForAnalysisFile(base);

  for (String directoryName : sortedList(plate)) {
    if (!directoryName.startsWith("Well")) {
      continue;
    }

    Location well = new Location(plate, directoryName);
    for (String fileName : sortedList(well)) {
      String path = new Location(well, fileName).getAbsolutePath();
      if (isThisType(path) &&
        checkSuffix(path, new String[] {"tif", "tiff"}))
      {
        return path;
      }
    }
  }

  throw new FormatException("Could not locate an appropriate TIFF file.");
}

private Location findPlateForAnalysisFile(Location base) {
  Location parent = base.getParentFile();

  if ("Batchresults".equals(parent.getName())) {
    Location experiment = parent.getParentFile();
    String[] plates = sortedList(experiment);
    return new Location(experiment, plates[0]);
  }

  return "results".equals(parent.getName()) ? parent.getParentFile() : parent;
}

private void initializeSingleFile(String id)
  throws FormatException, IOException
{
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

private void initializeGroupedFiles(String id)
  throws FormatException, IOException
{
  LOGGER.info("Building list of TIFF files");

  analysisFiles = new ArrayList<AnalysisFile>();

  DatasetLayout layout = locateDataset(id);
  collectExperimentAnalysisFiles(
    layout.experiment, layout.plateNumber);
  List<String> wellDirectories = collectPlateContents(layout.plate);

  LOGGER.debug("Found {} wells.", wellDirectories.size());

  WellLayout[] wells = initializeWells(wellDirectories);
  populateCoreMetadata(wells);
  populateAnalysisMetadata();
  populateMetadataStore(
    layout.experiment, layout.plateName, wellDirectories.size());
}

private DatasetLayout locateDataset(String id) {
  Location baseFile = new Location(id).getAbsoluteFile();
  Location plate = baseFile.getParentFile().getParentFile();
  String plateName = plate.getName();

  if (!isPlateDirectoryName(plateName)) {
    plate = plate.getParentFile();
    plateName = plate.getName();
  }

  int plateNumber = Integer.parseInt(plateName.substring(0, 3));
  return new DatasetLayout(
    plate, plate.getParentFile(), plateName, plateNumber);
}

private boolean isPlateDirectoryName(String name) {
  return name.length() == 3 ||
    (name.length() > 3 &&
      name.replaceAll("\\d", "").startsWith("-"));
}

private void collectExperimentAnalysisFiles(
  Location experiment, int plateNumber)
{
  for (String directoryName : sortedList(experiment)) {
    if (!"Batchresults".equals(directoryName)) {
      continue;
    }

    Location batchResults = new Location(experiment, directoryName);
    for (String resultName : sortedList(batchResults)) {
      Location result = new Location(batchResults, resultName);

      if (resultName.startsWith("NEO_Results")) {
        resultFile = result.getAbsolutePath();
        addAnalysisFile(resultFile, null, null);
      }
      else if (resultName.startsWith("NEO_PlateOutput_")) {
        int resultPlate =
          Integer.parseInt(resultName.substring(16, 19));
        if (resultPlate == plateNumber) {
          addAnalysisFile(result.getAbsolutePath(), 0, null);
        }
      }
    }
  }
}

private List<String> collectPlateContents(Location plate) {
  List<String> wellDirectories = new ArrayList<String>();

  for (String entryName : sortedList(plate)) {
    Location entry = new Location(plate, entryName);

    if (isPotentialWellDirectory(entry)) {
      if (containsTiffOrSubdirectory(entry)) {
        wellDirectories.add(entry.getAbsolutePath());
      }
    }
    else if ("results".equals(entry.getName())) {
      collectPlateAnalysisFiles(entry);
    }
    else if ("Nugenesistemplate.txt".equals(entry.getName())) {
      templateFile = entry.getAbsolutePath();
    }
  }

  return wellDirectories;
}

private boolean isPotentialWellDirectory(Location directory) {
  String name = directory.getName();
  return name.startsWith("Well") || name.length() == 4;
}

private boolean containsTiffOrSubdirectory(Location well) {
  String[] contents = well.list(true);
  if (contents == null) {
    return false;
  }

  Arrays.sort(contents);
  for (String name : contents) {
    Location child = new Location(well, name);
    if (name.toLowerCase().endsWith(".tif") || child.isDirectory()) {
      return true;
    }
  }
  return false;
}

private void collectPlateAnalysisFiles(Location resultsDirectory) {
  for (String resultName : sortedList(resultsDirectory)) {
    if (isProprietaryStateFile(resultName)) {
      continue;
    }

    Integer well = null;
    if (resultName.toLowerCase().startsWith("well")) {
      well = Integer.valueOf(
        Integer.parseInt(resultName.substring(4, 8)) - 1);
    }

    Location result = new Location(resultsDirectory, resultName);
    addAnalysisFile(result.getAbsolutePath(), 0, well);
  }
}

private boolean isProprietaryStateFile(String fileName) {
  return fileName.endsWith(".sav") ||
    fileName.endsWith(".dsv") ||
    fileName.endsWith(".dat");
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

private WellLayout[] initializeWells(List<String> wellDirectories)
  throws FormatException
{
  String[] wells =
    wellDirectories.toArray(new String[wellDirectories.size()]);
  Arrays.sort(wells);

  int wellCount = wells.length;
  readers = new MinimalTiffReader[wellCount][];
  tiffs = new String[wellCount][];
  wellNumber = new int[wellCount];

  WellLayout[] layouts = new WellLayout[wellCount];
  for (int wellIndex = 0; wellIndex < wellCount; wellIndex++) {
    layouts[wellIndex] = initializeWell(wells[wellIndex], wellIndex);
  }

  return layouts;
}

private WellLayout initializeWell(String wellPath, int wellIndex)
  throws FormatException
{
  Location well = new Location(wellPath);
  wellNumber[wellIndex] = parseWellNumber(well.getName());

  String[] contents = sortedList(well);
  List<String> tiffPaths = collectTiffs(well, contents);

  int channelCount = 0;
  if (tiffPaths.isEmpty()) {
    LOGGER.debug("No TIFFs in well directory {}", wellPath);
    channelCount = collectTiffsFromChannelDirectories(
      well, contents, tiffPaths);
  }

  String[] wellTiffs = tiffPaths.toArray(new String[tiffPaths.size()]);
  if (ArrayUtils.isEmpty(wellTiffs)) {
    throw new FormatException(
      "Empty dataset - No tiff files were found.");
  }

  WellLayout layout = inspectFilePattern(wellTiffs, channelCount);
  Arrays.sort(wellTiffs);

  tiffs[wellIndex] = wellTiffs;
  readers[wellIndex] = createReaders(wellTiffs.length);

  LOGGER.debug(
    "Well {} has {} files.", wellIndex, wellTiffs.length);
  return layout;
}

private int parseWellNumber(String wellName) {
  return Integer.parseInt(wellName.replaceAll("Well", "")) - 1;
}

private List<String> collectTiffs(
  Location directory, String[] contents)
{
  List<String> files = new ArrayList<String>();
  for (String name : contents) {
    if (isTiffFile(name)) {
      files.add(new Location(directory, name).getAbsolutePath());
    }
  }
  return files;
}

private int collectTiffsFromChannelDirectories(
  Location well, String[] contents, List<String> tiffPaths)
{
  int channelCount = 0;

  for (String directoryName : contents) {
    Location channel = new Location(well, directoryName);
    if (directoryName.length() != 1 || !channel.isDirectory()) {
      continue;
    }

    channelCount++;
    for (String fileName : sortedList(channel)) {
      if (isTiffFile(fileName)) {
        tiffPaths.add(
          new Location(channel, fileName).getAbsolutePath());
      }
    }
  }

  return channelCount;
}

private boolean isTiffFile(String fileName) {
  String lowerCaseName = fileName.toLowerCase();
  return lowerCaseName.endsWith(".tif") ||
    lowerCaseName.endsWith(".tiff");
}

private WellLayout inspectFilePattern(
  String[] wellTiffs, int initialChannelCount)
  throws FormatException
{
  Location firstTiff = new Location(wellTiffs[0]);
  Location parent = firstTiff.getParentFile();
  String[] parentContents = parent.list();
  Arrays.sort(parentContents);

  List<String> names = new ArrayList<String>();
  for (String name : parentContents) {
    names.add(new Location(parent, name).getName());
  }

  String pattern = FilePattern.findPattern(
    firstTiff.getName(), null,
    names.toArray(new String[names.size()]));
  FilePattern filePattern = new FilePattern(pattern);

  String[] prefixes = filePattern.getPrefixes();
  int[] counts = filePattern.getCount();
  WellLayout layout = new WellLayout(initialChannelCount);

  for (int block = prefixes.length - 1; block >= 0; block--) {
    String prefix = normalizePatternPrefix(prefixes[block]);
    applyPatternBlock(layout, prefix, block, counts[block]);
  }

  return layout;
}

private String normalizePatternPrefix(String prefix) {
  String normalized = prefix.toLowerCase();
  return normalized.substring(normalized.lastIndexOf("_") + 1);
}

private void applyPatternBlock(
  WellLayout layout, String blockName, int blockIndex, int count)
  throws FormatException
{
  if ("z".equals(blockName)) {
    layout.zCount = count;
    layout.order += 'Z';
  }
  else if ("t".equals(blockName)) {
    layout.tCount = count;
    layout.order += 'T';
  }
  else if ("mode".equals(blockName)) {
    layout.cCount = count;
    layout.order += 'C';
  }
  else if ("im".equals(blockName)) {
    tileRows = count;
  }
  else if ("".equals(blockName)) {
    tileCols = count;
  }
  else if (isNumericBlock(blockName)) {
    applyNumericPatternBlock(layout, blockIndex, count);
  }
  else {
    throw new FormatException(
      "Unsupported block '" + blockName);
  }
}

private boolean isNumericBlock(String blockName) {
  return blockName.replaceAll("\\d", "").length() == 0;
}

private void applyNumericPatternBlock(
  WellLayout layout, int blockIndex, int count)
{
  switch (blockIndex) {
    case 3:
      tileRows = count;
      break;
    case 2:
      tileCols = count;
      break;
    case 1:
      layout.tCount = count;
      layout.order += 'T';
      break;
    case 0:
      layout.zCount = count;
      layout.order += 'Z';
      break;
    default:
      break;
  }
}

private MinimalTiffReader[] createReaders(int count) {
  MinimalTiffReader[] wellReaders = new MinimalTiffReader[count];
  for (int index = 0; index < count; index++) {
    wellReaders[index] = new MinimalTiffReader();
  }
  return wellReaders;
}

private void populateCoreMetadata(WellLayout[] wells)
  throws FormatException, IOException
{
  LOGGER.info("Populating core metadata");

  if (readers.length == 0) {
    throw new FormatException("No wells were found.");
  }

  readers[0][0].setId(tiffs[0][0]);
  tileWidth = readers[0][0].getSizeX();
  tileHeight = readers[0][0].getSizeY();

  tileCols = tileCols == 0 ? 1 : tileCols;
  tileRows = tileRows == 0 ? 1 : tileRows;

  bpp = new int[wells.length];
  core.clear();

  for (int series = 0; series < wells.length; series++) {
    CoreMetadata metadata =
      createCoreMetadata(wells[series]);
    core.add(metadata);
    bpp[series] =
      FormatTools.getBytesPerPixel(metadata.pixelType);
  }
}

private CoreMetadata createCoreMetadata(WellLayout well) {
  CoreMetadata metadata = new CoreMetadata();

  metadata.sizeZ = atLeastOne(well.zCount);
  metadata.sizeC = atLeastOne(well.cCount);
  metadata.sizeT = atLeastOne(well.tCount);
  metadata.sizeX = tileWidth * tileCols;
  metadata.sizeY = tileHeight * tileRows;

  MinimalTiffReader source = readers[0][0];
  metadata.pixelType = source.getPixelType();
  metadata.sizeC *= source.getSizeC();
  metadata.rgb = source.isRGB();
  metadata.littleEndian = source.isLittleEndian();
  metadata.interleaved = source.isInterleaved();
  metadata.indexed = source.isIndexed();
  metadata.falseColor = source.isFalseColor();
  metadata.dimensionOrder =
    completeDimensionOrder(well.order);

  metadata.imageCount =
    metadata.sizeZ * metadata.sizeT * well.cCount;
  if (metadata.imageCount == 0) {
    metadata.imageCount = 1;
  }

  return metadata;
}

private int atLeastOne(int value) {
  return value == 0 ? 1 : value;
}

private String completeDimensionOrder(String order) {
  StringBuilder result = new StringBuilder(order);
  appendDimensionIfMissing(result, 'Z');
  appendDimensionIfMissing(result, 'C');
  appendDimensionIfMissing(result, 'T');
  return result.toString();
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
    addAnalysisRows(columns, rows);
  }
}

private void addKeyValueMetadata(String line) {
  String[] values = line.split("\t");
  if (values[0].endsWith(":")) {
    values[0] =
      values[0].substring(0, values[0].length() - 1);
  }

  if (values.length >= 2) {
    addGlobalMeta(values[0], values[1]);
  }
}

private void addAnalysisRows(
  String[] columns, List<String> rows)
{
  for (String row : rows) {
    String[] values = row.split("\t");

    for (int column = 3; column < columns.length; column++) {
      addGlobalMeta(
        "Plate " + values[0] + ", Well " + values[2] +
          " " + columns[column],
        values[column]);

      if ("AreaCode".equals(columns[column])) {
        String wellID = values[column].replaceAll("\\D", "");
        wellColumns = Integer.parseInt(wellID);
      }
    }
  }
}

private void populateMetadataStore(
  Location experiment, String plateDirectoryName, int wellCount)
  throws FormatException, IOException
{
  LOGGER.info("Populating MetadataStore");

  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  determinePlateColumnCount(wellCount);
  populatePlateMetadata(store, wellCount);
  populateWellMetadata(store, wellCount);

  MetadataLevel level =
    getMetadataOptions().getMetadataLevel();
  if (level == MetadataLevel.MINIMUM) {
    return;
  }

  populateExtendedMetadata(
    store, experiment, plateDirectoryName, wellCount, level);
}

private void determinePlateColumnCount(int wellCount) {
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
  store.setPlateID(
    MetadataTools.createLSID("Plate", 0), 0);

  String acquisitionID =
    MetadataTools.createLSID("PlateAcquisition", 0, 0);
  store.setPlateAcquisitionID(acquisitionID, 0, 0);
  store.setPlateAcquisitionMaximumFieldCount(
    new PositiveInteger(1), 0, 0);

  int rowCount =
    wellCount >= wellColumns ? wellCount / wellColumns : 1;
  store.setPlateRows(new PositiveInteger(rowCount), 0);
  store.setPlateColumns(
    new PositiveInteger(wellColumns), 0);
}

private void populateWellMetadata(
  MetadataStore store, int wellCount)
{
  for (int well = 0; well < wellCount; well++) {
    int wellIndex = wellNumber[well];
    int row = wellIndex / wellColumns;
    int column = wellIndex % wellColumns;
    String rowName = FormatTools.getWellRowName(row);

    store.setWellID(
      MetadataTools.createLSID("Well", 0, well), 0, well);
    store.setWellRow(
      new NonNegativeInteger(row), 0, well);
    store.setWellColumn(
      new NonNegativeInteger(column), 0, well);

    String imageID =
      MetadataTools.createLSID("Image", well);
    String sampleID =
      MetadataTools.createLSID("WellSample", 0, well, 0);

    store.setWellSampleID(sampleID, 0, well, 0);
    store.setWellSampleIndex(
      new NonNegativeInteger(well), 0, well, 0);
    store.setImageID(imageID, well);
    store.setImageName(
      "Well " + rowName + (column + 1), well);
    store.setWellSampleImageRef(
      imageID, 0, well, 0);
    store.setPlateAcquisitionWellSampleRef(
      sampleID, 0, 0, well);
  }
}

private void populateExtendedMetadata(
  MetadataStore store, Location experiment,
  String plateDirectoryName, int wellCount, MetadataLevel level)
  throws FormatException, IOException
{
  String experimentID =
    MetadataTools.createLSID("Experiment", 0);

  store.setExperimentID(experimentID, 0);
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

  populateInstrumentReferences(
    store, experimentID, wellCount);
  collectRoiFiles();

  if (level != MetadataLevel.NO_OVERLAYS) {
    populateRois(store);
  }
}

private void populateInstrumentReferences(
  MetadataStore store, String experimentID, int wellCount)
{
  String instrumentID =
    MetadataTools.createLSID("Instrument", 0);

  for (int well = 0; well < wellCount; well++) {
    store.setImageExperimentRef(experimentID, well);
    store.setInstrumentID(instrumentID, 0);
    store.setImageInstrumentRef(instrumentID, well);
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

private void populateRois(MetadataStore store)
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
    int well = position[0];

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
        store, well, nextRoi, file);
    }
  }
}

private int populateDetailRois(
  MetadataStore store, String file, int[] position, int nextRoi)
  throws IOException
{
  String[] lines = DataTools.readFile(file).split("\n");
  int header = findDetailHeader(lines);

  if (header >= lines.length) {
    return nextRoi;
  }

  List<String> columnNames =
    Arrays.asList(lines[header].split("\t"));

  for (int line = header + 1; line < lines.length; line++) {
    populateROI(
      columnNames, lines[line].split("\t"), position[0],
      nextRoi++, position[1], position[2], store);
  }

  return nextRoi;
}

private int findDetailHeader(String[] lines) {
  int index = 0;
  while (index < lines.length &&
    !lines[index].startsWith("Label"))
  {
    index++;
  }
  return index;
}

private int populateAllModesOverlay(
  MetadataStore store, String file, int[] position,
  Color[] colors, int nextRoi)
{
  int channel = position[3];
  if (colors[channel] != null) {
    return nextRoi;
  }

  try {
    colors[channel] = getChannelColorFromFile(file);
  }
  catch (IOException e) {
    return nextRoi;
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

private String[] sortedList(Location directory) {
  String[] entries = directory.list(true);
  Arrays.sort(entries);
  return entries;
}

private static final class DatasetLayout {
  private final Location plate;
  private final Location experiment;
  private final String plateName;
  private final int plateNumber;

  private DatasetLayout(
    Location plate, Location experiment,
    String plateName, int plateNumber)
  {
    this.plate = plate;
    this.experiment = experiment;
    this.plateName = plateName;
    this.plateNumber = plateNumber;
  }
}

private static final class WellLayout {
  private int zCount;
  private int cCount;
  private int tCount;
  private String order = "XY";

  private WellLayout(int channelCount) {
    cCount = channelCount;
  }
}