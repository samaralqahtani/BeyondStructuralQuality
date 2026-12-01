protected void initFile(String id) throws FormatException, IOException {
  super.initFile(id);

  if (checkSuffix(id, "txt")) {
    initFromRelatedTiff(id);
    return;
  }

  if (!isGroupFiles()) {
    initSingleFile(id);
    return;
  }

  analysisFiles = new ArrayList<AnalysisFile>();

  LOGGER.info("Building list of TIFF files");

  Location baseFile = new Location(id).getAbsoluteFile();
  Location plate = findPlateDirectory(baseFile);
  String plateName = plate.getName();
  int plateNumber = Integer.parseInt(plateName.substring(0, 3));
  Location experiment = plate.getParentFile();

  collectBatchAnalysisFiles(experiment, plateNumber);

  PlateContents plateContents = scanPlateDirectory(plate);
  templateFile = plateContents.templateFile;

  String[] wells = plateContents.wellDirectories.toArray(new String[0]);
  Arrays.sort(wells);

  LOGGER.debug("Found {} wells.", wells.length);

  WellLayout[] layouts = initializeWells(wells);
  initializeCoreMetadata(layouts);

  LOGGER.info("Populating metadata hashtable");
  parseResultMetadata();

  LOGGER.info("Populating MetadataStore");

  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  initializePlateMetadata(store, wells.length);
  initializeWellMetadata(store, wells.length);

  MetadataLevel level = getMetadataOptions().getMetadataLevel();
  if (level != MetadataLevel.MINIMUM) {
    initializeExtendedMetadata(
      store, experiment, plateName, wells.length, level);
  }
}

private void initFromRelatedTiff(String id)
  throws FormatException, IOException
{
  Location base = new Location(id).getAbsoluteFile();
  Location plate;

  if ("Batchresults".equals(base.getParentFile().getName())) {
    Location experiment = base.getParentFile().getParentFile();
    String[] plates = sortedList(experiment, true);
    if (plates.length == 0) {
      throw new FormatException(
        "Could not locate an appropriate TIFF file.");
    }
    plate = new Location(experiment, plates[0]);
  }
  else {
    plate = base.getParentFile();
    if ("results".equals(plate.getName())) {
      plate = plate.getParentFile();
    }
  }

  for (String entry : sortedList(plate, true)) {
    if (!entry.startsWith("Well")) {
      continue;
    }

    Location well = new Location(plate, entry);
    for (String file : sortedList(well, true)) {
      String path = new Location(well, file).getAbsolutePath();
      if (isThisType(path) &&
        checkSuffix(path, new String[] {"tif", "tiff"}))
      {
        initFile(path);
        return;
      }
    }
  }

  throw new FormatException("Could not locate an appropriate TIFF file.");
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

private Location findPlateDirectory(Location baseFile) {
  Location plate = baseFile.getParentFile().getParentFile();
  String name = plate.getName();

  boolean standardPlateName = name.length() == 3;
  boolean barcodePlateName = name.length() > 3 &&
    name.replaceAll("\\d", "").startsWith("-");

  return standardPlateName || barcodePlateName
    ? plate : plate.getParentFile();
}

private void collectBatchAnalysisFiles(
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
      else if (result.startsWith("NEO_PlateOutput_") &&
        result.length() >= 19)
      {
        int resultPlate = Integer.parseInt(result.substring(16, 19));
        if (resultPlate == plateNumber) {
          addAnalysisFile(file.getAbsolutePath(), 0, null);
        }
      }
    }
  }
}

private PlateContents scanPlateDirectory(Location plate) {
  PlateContents contents = new PlateContents();

  for (String entry : sortedList(plate, true)) {
    Location file = new Location(plate, entry);
    String name = file.getName();

    if (isWellDirectoryName(name) && isValidWellDirectory(file)) {
      contents.wellDirectories.add(file.getAbsolutePath());
    }
    else if ("results".equals(name)) {
      collectPlateAnalysisFiles(file);
    }
    else if ("Nugenesistemplate.txt".equals(name)) {
      contents.templateFile = file.getAbsolutePath();
    }
  }

  return contents;
}

private boolean isWellDirectoryName(String name) {
  return name.startsWith("Well") || name.length() == 4;
}

private boolean isValidWellDirectory(Location well) {
  String[] entries = well.list(true);
  if (entries == null) {
    return false;
  }

  Arrays.sort(entries);
  for (String entry : entries) {
    if (entry.toLowerCase().endsWith(".tif") ||
      new Location(well, entry).isDirectory())
    {
      return true;
    }
  }
  return false;
}

private void collectPlateAnalysisFiles(Location resultsDirectory) {
  for (String result : sortedList(resultsDirectory, true)) {
    if (result.endsWith(".sav") ||
      result.endsWith(".dsv") ||
      result.endsWith(".dat"))
    {
      continue;
    }

    Integer well = null;
    if (result.toLowerCase().startsWith("well")) {
      well = Integer.parseInt(result.substring(4, 8)) - 1;
    }

    Location file = new Location(resultsDirectory, result);
    addAnalysisFile(file.getAbsolutePath(), 0, well);
  }
}

private void addAnalysisFile(
  String filename, Integer plate, Integer well)
{
  AnalysisFile analysisFile = new AnalysisFile();
  analysisFile.filename = filename;
  if (plate != null) {
    analysisFile.plate = plate;
  }
  if (well != null) {
    analysisFile.well = well;
  }
  analysisFiles.add(analysisFile);
}

private WellLayout[] initializeWells(String[] wells)
  throws FormatException
{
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
  String wellName = well.getName().replaceAll("Well", "");
  wellNumber[wellIndex] = Integer.parseInt(wellName) - 1;

  String[] entries = sortedList(well, true);
  List<String> files = collectTiffs(well, entries);

  WellLayout layout = new WellLayout();
  if (files.isEmpty()) {
    LOGGER.debug("No TIFFs in well directory {}", wellPath);
    collectTiffsFromChannelDirectories(well, entries, files, layout);
  }

  String[] wellTiffs = files.toArray(new String[0]);
  if (ArrayUtils.isEmpty(wellTiffs)) {
    throw new FormatException(
      "Empty dataset - No tiff files were found.");
  }

  Arrays.sort(wellTiffs);
  determineWellLayout(wellTiffs[0], layout);

  tiffs[wellIndex] = wellTiffs;
  readers[wellIndex] = createReaders(wellTiffs.length);

  LOGGER.debug("Well {} has {} files.", wellIndex, wellTiffs.length);
  return layout;
}

private List<String> collectTiffs(Location directory, String[] entries) {
  List<String> files = new ArrayList<String>();
  for (String entry : entries) {
    if (isTiff(entry)) {
      files.add(new Location(directory, entry).getAbsolutePath());
    }
  }
  return files;
}

private void collectTiffsFromChannelDirectories(
  Location well, String[] entries, List<String> files, WellLayout layout)
{
  for (String entry : entries) {
    Location channelDirectory = new Location(well, entry);
    if (entry.length() != 1 || !channelDirectory.isDirectory()) {
      continue;
    }

    layout.sizeC++;
    files.addAll(collectTiffs(
      channelDirectory, sortedList(channelDirectory, true)));
  }
}

private boolean isTiff(String filename) {
  String lowerCaseName = filename.toLowerCase();
  return lowerCaseName.endsWith(".tif") ||
    lowerCaseName.endsWith(".tiff");
}

private MinimalTiffReader[] createReaders(int count) {
  MinimalTiffReader[] wellReaders = new MinimalTiffReader[count];
  for (int i = 0; i < count; i++) {
    wellReaders[i] = new MinimalTiffReader();
  }
  return wellReaders;
}

private void determineWellLayout(String firstTiffPath, WellLayout layout)
  throws FormatException
{
  Location firstTiff = new Location(firstTiffPath);
  Location parent = firstTiff.getParentFile();

  List<String> names = new ArrayList<String>();
  for (String file : sortedList(parent, false)) {
    names.add(new Location(parent, file).getName());
  }

  String pattern = FilePattern.findPattern(
    firstTiff.getName(), null, names.toArray(new String[0]));
  FilePattern filePattern = new FilePattern(pattern);

  String[] blocks = filePattern.getPrefixes();
  int[] counts = filePattern.getCount();

  layout.order = "XY";
  for (int block = blocks.length - 1; block >= 0; block--) {
    applyPatternBlock(
      normalizePatternBlock(blocks[block]), block, counts[block], layout);
  }
}

private String normalizePatternBlock(String block) {
  String normalized = block.toLowerCase();
  return normalized.substring(normalized.lastIndexOf('_') + 1);
}

private void applyPatternBlock(
  String block, int index, int count, WellLayout layout)
  throws FormatException
{
  if ("z".equals(block)) {
    layout.sizeZ = count;
    layout.order += 'Z';
  }
  else if ("t".equals(block)) {
    layout.sizeT = count;
    layout.order += 'T';
  }
  else if ("mode".equals(block)) {
    layout.sizeC = count;
    layout.order += 'C';
  }
  else if ("im".equals(block)) {
    tileRows = count;
  }
  else if (block.length() == 0) {
    tileCols = count;
  }
  else if (block.replaceAll("\\d", "").length() == 0) {
    applyNumericPatternBlock(index, count, layout);
  }
  else {
    throw new FormatException("Unsupported block '" + block);
  }
}

private void applyNumericPatternBlock(
  int index, int count, WellLayout layout)
{
  switch (index) {
    case 3:
      tileRows = count;
      break;
    case 2:
      tileCols = count;
      break;
    case 0:
      layout.sizeZ = count;
      layout.order += 'Z';
      break;
    case 1:
      layout.sizeT = count;
      layout.order += 'T';
      break;
    default:
      break;
  }
}

private void initializeCoreMetadata(WellLayout[] layouts)
  throws FormatException, IOException
{
  LOGGER.info("Populating core metadata");

  if (readers.length == 0) {
    throw new FormatException("No wells were found.");
  }

  readers[0][0].setId(tiffs[0][0]);
  tileWidth = readers[0][0].getSizeX();
  tileHeight = readers[0][0].getSizeY();

  tileCols = Math.max(tileCols, 1);
  tileRows = Math.max(tileRows, 1);

  bpp = new int[tiffs.length];
  core.clear();

  for (int series = 0; series < tiffs.length; series++) {
    CoreMetadata metadata = createCoreMetadata(layouts[series]);
    core.add(metadata);
    bpp[series] = FormatTools.getBytesPerPixel(metadata.pixelType);
  }
}

private CoreMetadata createCoreMetadata(WellLayout layout) {
  CoreMetadata metadata = new CoreMetadata();

  metadata.sizeZ = Math.max(layout.sizeZ, 1);
  metadata.sizeC = Math.max(layout.sizeC, 1);
  metadata.sizeT = Math.max(layout.sizeT, 1);
  metadata.sizeX = tileWidth * tileCols;
  metadata.sizeY = tileHeight * tileRows;
  metadata.pixelType = readers[0][0].getPixelType();
  metadata.sizeC *= readers[0][0].getSizeC();
  metadata.rgb = readers[0][0].isRGB();
  metadata.littleEndian = readers[0][0].isLittleEndian();
  metadata.interleaved = readers[0][0].isInterleaved();
  metadata.indexed = readers[0][0].isIndexed();
  metadata.falseColor = readers[0][0].isFalseColor();
  metadata.dimensionOrder = completeDimensionOrder(layout.order);

  metadata.imageCount =
    metadata.sizeZ * metadata.sizeT * layout.sizeC;
  if (metadata.imageCount == 0) {
    metadata.imageCount = 1;
  }

  return metadata;
}

private String completeDimensionOrder(String order) {
  String completed = order;
  if (completed.indexOf('Z') < 0) {
    completed += 'Z';
  }
  if (completed.indexOf('C') < 0) {
    completed += 'C';
  }
  if (completed.indexOf('T') < 0) {
    completed += 'T';
  }
  return completed;
}

private void parseResultMetadata() throws IOException {
  if (resultFile == null ||
    getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM)
  {
    return;
  }

  String[] columns = null;
  List<String> rows = new ArrayList<String>();
  boolean keyValueSection = true;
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

  if (columns != null) {
    addResultRows(columns, rows);
  }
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

private void addResultRows(String[] columns, List<String> rows) {
  for (String row : rows) {
    String[] values = row.split("\t");
    int columnCount = Math.min(columns.length, values.length);

    for (int column = 3; column < columnCount; column++) {
      addGlobalMeta(
        "Plate " + values[0] + ", Well " + values[2] + " " +
          columns[column],
        values[column]);

      if ("AreaCode".equals(columns[column])) {
        String wellID = values[column].replaceAll("\\D", "");
        wellColumns = Integer.parseInt(wellID);
      }
    }
  }
}

private void initializePlateMetadata(
  MetadataStore store, int wellCount)
{
  determineWellColumns(wellCount);

  store.setPlateID(MetadataTools.createLSID("Plate", 0), 0);

  String acquisitionID =
    MetadataTools.createLSID("PlateAcquisition", 0, 0);
  store.setPlateAcquisitionID(acquisitionID, 0, 0);
  store.setPlateAcquisitionMaximumFieldCount(
    new PositiveInteger(1), 0, 0);

  int rowCount = wellCount >= wellColumns
    ? wellCount / wellColumns : 1;
  store.setPlateRows(new PositiveInteger(rowCount), 0);
  store.setPlateColumns(new PositiveInteger(wellColumns), 0);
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

private void initializeWellMetadata(
  MetadataStore store, int wellCount)
{
  for (int well = 0; well < wellCount; well++) {
    int wellIndex = wellNumber[well];
    int row = wellIndex / wellColumns;
    int column = wellIndex % wellColumns;
    String rowName = FormatTools.getWellRowName(row);

    store.setWellID(
      MetadataTools.createLSID("Well", 0, well), 0, well);
    store.setWellRow(new NonNegativeInteger(row), 0, well);
    store.setWellColumn(new NonNegativeInteger(column), 0, well);

    String imageID = MetadataTools.createLSID("Image", well);
    String sampleID =
      MetadataTools.createLSID("WellSample", 0, well, 0);

    store.setWellSampleID(sampleID, 0, well, 0);
    store.setWellSampleIndex(
      new NonNegativeInteger(well), 0, well, 0);
    store.setImageID(imageID, well);
    store.setImageName(
      "Well " + rowName + (column + 1), well);
    store.setWellSampleImageRef(imageID, 0, well, 0);
    store.setPlateAcquisitionWellSampleRef(
      sampleID, 0, 0, well);
  }
}

private void initializeExtendedMetadata(
  MetadataStore store, Location experiment, String plateName,
  int wellCount, MetadataLevel level)
  throws FormatException, IOException
{
  String experimentID = MetadataTools.createLSID("Experiment", 0);
  store.setExperimentID(experimentID, 0);
  store.setExperimentType(
    MetadataTools.getExperimentType("Other"), 0);
  store.setExperimentDescription(experiment.getName(), 0);

  store.setPlateColumnNamingConvention(
    MetadataTools.getNamingConvention("Number"), 0);
  store.setPlateRowNamingConvention(
    MetadataTools.getNamingConvention("Letter"), 0);

  parseTemplateFile(store);

  String displayPlateName =
    plateName.substring(plateName.indexOf('-') + 1);
  store.setPlateName(displayPlateName, 0);
  store.setPlateExternalIdentifier(displayPlateName, 0);

  String instrumentID = MetadataTools.createLSID("Instrument", 0);
  store.setInstrumentID(instrumentID, 0);
  for (int well = 0; well < wellCount; well++) {
    store.setImageExperimentRef(experimentID, well);
    store.setImageInstrumentRef(instrumentID, well);
  }

  collectRoiFiles();

  if (level != MetadataLevel.NO_OVERLAYS) {
    populateOverlays(store);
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

private void populateOverlays(MetadataStore store)
  throws FormatException, IOException
{
  Color[] colors = new Color[getSizeC()];
  int nextROI = 0;

  for (AnalysisFile analysisFile : analysisFiles) {
    String file = analysisFile.filename;
    String name = new Location(file).getName();

    if (!name.startsWith("Well")) {
      continue;
    }

    int[] position = getPositionFromFile(file);
    int well = position[0];

    if (name.endsWith("detail.txt")) {
      nextROI = populateDetailRois(
        file, well, position, nextROI, store);
    }
    else if (name.endsWith("AllModesOverlay.tif")) {
      nextROI = populateAllModesOverlay(
        file, well, position, nextROI, colors, store);
    }
    else if (name.endsWith("overlay.tif")) {
      nextROI += parseMasks(store, well, nextROI, file);
    }
  }
}

private int populateDetailRois(
  String file, int well, int[] position, int nextROI,
  MetadataStore store)
  throws IOException
{
  String[] lines = DataTools.readFile(file).split("\n");
  int header = 0;

  while (header < lines.length &&
    !lines[header].startsWith("Label"))
  {
    header++;
  }

  if (header >= lines.length) {
    return nextROI;
  }

  List<String> columnNames =
    Arrays.asList(lines[header].split("\t"));

  for (int row = header + 1; row < lines.length; row++) {
    populateROI(
      columnNames, lines[row].split("\t"), well, nextROI++,
      position[1], position[2], store);
  }

  return nextROI;
}

private int populateAllModesOverlay(
  String file, int well, int[] position, int nextROI,
  Color[] colors, MetadataStore store)
  throws FormatException, IOException
{
  int channel = position[3];
  if (channel < 0 || channel >= colors.length ||
    colors[channel] != null)
  {
    return nextROI;
  }

  try {
    colors[channel] = getChannelColorFromFile(file);
  }
  catch (IOException e) {
    return nextROI;
  }

  if (colors[channel] == null) {
    return nextROI;
  }

  for (int series = 0; series < getSeriesCount(); series++) {
    store.setChannelColor(colors[channel], series, channel);
  }

  if (channel == 0) {
    nextROI += parseMasks(store, well, nextROI, file);
  }
  return nextROI;
}

private String[] sortedList(Location directory, boolean noHidden) {
  String[] entries = noHidden ? directory.list(true) : directory.list();
  if (entries == null) {
    return new String[0];
  }

  Arrays.sort(entries);
  return entries;
}

private static final class PlateContents {
  private final List<String> wellDirectories =
    new ArrayList<String>();
  private String templateFile;
}

private static final class WellLayout {
  private int sizeZ;
  private int sizeC;
  private int sizeT;
  private String order;
}