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

  LOGGER.info("Building list of TIFF files");

  analysisFiles = new ArrayList<>();
  DatasetLayout layout = locateDataset(id);

  collectExperimentAnalysisFiles(
    layout.experiment, layout.plateNumber, analysisFiles);
  collectPlateContents(layout.plate, analysisFiles, layout.wellDirectories);

  initializeWells(layout.wellDirectories);
  populateCoreMetadata();

  LOGGER.info("Populating metadata hashtable");
  populateAnalysisMetadata();

  LOGGER.info("Populating MetadataStore");
  populateMetadataStore(layout);
}

private String findRepresentativeTiff(String id)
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
      if (isThisType(path) &&
        checkSuffix(path, new String[] {"tif", "tiff"}))
      {
        return path;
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

private void initializeSingleFile(String id)
  throws FormatException, IOException
{
  tiffs = new String[][] {{id}};
  readers = new MinimalTiffReader[][] {{new MinimalTiffReader()}};

  TiffReader reader = new TiffReader();
  try {
    reader.setMetadataStore(getMetadataStore());
    reader.setId(id);

    core = new ArrayList<>(reader.getCoreMetadataList());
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

private DatasetLayout locateDataset(String id) {
  Location baseFile = new Location(id).getAbsoluteFile();
  Location plate = baseFile.getParentFile().getParentFile();
  String plateName = plate.getName();

  if (!isPlateDirectoryName(plateName)) {
    plate = plate.getParentFile();
    plateName = plate.getName();
  }

  DatasetLayout layout = new DatasetLayout();
  layout.plate = plate;
  layout.plateName = plateName;
  layout.plateNumber = Integer.parseInt(plateName.substring(0, 3));
  layout.experiment = plate.getParentFile();
  layout.wellDirectories = new ArrayList<>();
  return layout;
}

private boolean isPlateDirectoryName(String name) {
  return name.length() == 3 ||
    (name.length() > 3 && name.replaceAll("\\d", "").startsWith("-"));
}

private void collectExperimentAnalysisFiles(
  Location experiment, int plateNumber, List<AnalysisFile> files)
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
        files.add(createAnalysisFile(resultFile, null, null));
      }
      else if (result.startsWith("NEO_PlateOutput_") &&
        Integer.parseInt(result.substring(16, 19)) == plateNumber)
      {
        files.add(createAnalysisFile(file.getAbsolutePath(), 0, null));
      }
    }
  }
}

private void collectPlateContents(
  Location plate, List<AnalysisFile> files, List<String> wellDirectories)
{
  for (String entry : sortedList(plate, true)) {
    Location file = new Location(plate, entry);
    String name = file.getName();

    if (isWellDirectoryName(name)) {
      if (containsTiffOrSubdirectory(file)) {
        wellDirectories.add(file.getAbsolutePath());
      }
    }
    else if ("results".equals(name)) {
      collectPlateAnalysisFiles(file, files);
    }
    else if ("Nugenesistemplate.txt".equals(name)) {
      templateFile = file.getAbsolutePath();
    }
  }
}

private boolean isWellDirectoryName(String name) {
  return name.startsWith("Well") || name.length() == 4;
}

private boolean containsTiffOrSubdirectory(Location directory) {
  String[] entries = directory.list(true);
  if (entries == null) {
    return false;
  }

  Arrays.sort(entries);
  for (String entry : entries) {
    Location file = new Location(directory, entry);
    if (entry.toLowerCase().endsWith(".tif") || file.isDirectory()) {
      return true;
    }
  }
  return false;
}

private void collectPlateAnalysisFiles(
  Location resultsDirectory, List<AnalysisFile> files)
{
  for (String result : sortedList(resultsDirectory, true)) {
    if (isProprietaryStateFile(result)) {
      continue;
    }

    Location file = new Location(resultsDirectory, result);
    Integer well = null;
    if (result.toLowerCase().startsWith("well")) {
      well = Integer.parseInt(result.substring(4, 8)) - 1;
    }

    files.add(createAnalysisFile(file.getAbsolutePath(), 0, well));
  }
}

private boolean isProprietaryStateFile(String name) {
  return name.endsWith(".sav") ||
    name.endsWith(".dsv") ||
    name.endsWith(".dat");
}

private AnalysisFile createAnalysisFile(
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
  return analysisFile;
}

private void initializeWells(List<String> wellDirectories)
  throws FormatException
{
  String[] wells = wellDirectories.toArray(new String[0]);
  Arrays.sort(wells);

  LOGGER.debug("Found {} wells.", wells.length);

  readers = new MinimalTiffReader[wells.length][];
  tiffs = new String[wells.length][];
  wellNumber = new int[wells.length];

  int[] zCounts = new int[wells.length];
  int[] cCounts = new int[wells.length];
  int[] tCounts = new int[wells.length];
  String[] dimensionOrders = new String[wells.length];

  for (int wellIndex = 0; wellIndex < wells.length; wellIndex++) {
    initializeWell(
      wellIndex, wells[wellIndex], zCounts, cCounts, tCounts, dimensionOrders);
  }

  wellInitialization = new WellInitialization(
    zCounts, cCounts, tCounts, dimensionOrders);
}

private void initializeWell(
  int wellIndex,
  String wellPath,
  int[] zCounts,
  int[] cCounts,
  int[] tCounts,
  String[] dimensionOrders) throws FormatException
{
  Location well = new Location(wellPath);
  wellNumber[wellIndex] =
    Integer.parseInt(well.getName().replaceAll("Well", "")) - 1;

  String[] entries = sortedList(well, true);
  List<String> tiffFiles = collectDirectTiffs(well, entries);

  if (tiffFiles.isEmpty()) {
    LOGGER.debug("No TIFFs in well directory {}", wellPath);
    collectChannelTiffs(well, entries, tiffFiles, cCounts, wellIndex);
  }

  if (tiffFiles.isEmpty()) {
    throw new FormatException("Empty dataset - No tiff files were found.");
  }

  String[] files = tiffFiles.toArray(new String[0]);
  analyzeFilePattern(
    files[0], wellIndex, zCounts, cCounts, tCounts, dimensionOrders);

  Arrays.sort(files);
  tiffs[wellIndex] = files;
  readers[wellIndex] = createReaders(files.length);

  LOGGER.debug("Well {} has {} files.", wellIndex, files.length);
}

private List<String> collectDirectTiffs(
  Location directory, String[] entries)
{
  List<String> files = new ArrayList<>();
  for (String entry : entries) {
    if (isTiffName(entry)) {
      files.add(new Location(directory, entry).getAbsolutePath());
    }
  }
  return files;
}

private void collectChannelTiffs(
  Location well,
  String[] entries,
  List<String> files,
  int[] cCounts,
  int wellIndex)
{
  for (String entry : entries) {
    Location channelDirectory = new Location(well, entry);
    if (entry.length() != 1 || !channelDirectory.isDirectory()) {
      continue;
    }

    cCounts[wellIndex]++;
    for (String tiff : sortedList(channelDirectory, true)) {
      if (isTiffName(tiff)) {
        files.add(new Location(channelDirectory, tiff).getAbsolutePath());
      }
    }
  }
}

private boolean isTiffName(String name) {
  String lowerCaseName = name.toLowerCase();
  return lowerCaseName.endsWith(".tif") ||
    lowerCaseName.endsWith(".tiff");
}

private MinimalTiffReader[] createReaders(int count) {
  MinimalTiffReader[] result = new MinimalTiffReader[count];
  for (int index = 0; index < count; index++) {
    result[index] = new MinimalTiffReader();
  }
  return result;
}

private void analyzeFilePattern(
  String firstTiffPath,
  int wellIndex,
  int[] zCounts,
  int[] cCounts,
  int[] tCounts,
  String[] dimensionOrders) throws FormatException
{
  Location firstTiff = new Location(firstTiffPath);
  Location parent = firstTiff.getParentFile();

  List<String> names = new ArrayList<>();
  for (String file : sortedList(parent, false)) {
    names.add(new Location(parent, file).getName());
  }

  FilePattern pattern = new FilePattern(FilePattern.findPattern(
    firstTiff.getName(), null, names.toArray(new String[0])));

  String[] prefixes = pattern.getPrefixes();
  int[] counts = pattern.getCount();
  StringBuilder order = new StringBuilder("XY");

  for (int block = prefixes.length - 1; block >= 0; block--) {
    String prefix = normalizePatternPrefix(prefixes[block]);
    processPatternBlock(
      prefix, block, counts[block], wellIndex,
      zCounts, cCounts, tCounts, order);
  }

  dimensionOrders[wellIndex] = order.toString();
}

private String normalizePatternPrefix(String prefix) {
  String normalized = prefix.toLowerCase();
  return normalized.substring(normalized.lastIndexOf('_') + 1);
}

private void processPatternBlock(
  String prefix,
  int block,
  int count,
  int wellIndex,
  int[] zCounts,
  int[] cCounts,
  int[] tCounts,
  StringBuilder order) throws FormatException
{
  if ("z".equals(prefix)) {
    zCounts[wellIndex] = count;
    order.append('Z');
  }
  else if ("t".equals(prefix)) {
    tCounts[wellIndex] = count;
    order.append('T');
  }
  else if ("mode".equals(prefix)) {
    cCounts[wellIndex] = count;
    order.append('C');
  }
  else if ("im".equals(prefix)) {
    tileRows = count;
  }
  else if (prefix.isEmpty()) {
    tileCols = count;
  }
  else if (isNumericPatternPrefix(prefix)) {
    processNumericPatternBlock(
      block, count, wellIndex, zCounts, tCounts, order);
  }
  else {
    throw new FormatException("Unsupported block '" + prefix);
  }
}

private boolean isNumericPatternPrefix(String prefix) {
  return prefix.replaceAll("\\d", "").isEmpty();
}

private void processNumericPatternBlock(
  int block,
  int count,
  int wellIndex,
  int[] zCounts,
  int[] tCounts,
  StringBuilder order)
{
  switch (block) {
    case 3:
      tileRows = count;
      break;
    case 2:
      tileCols = count;
      break;
    case 0:
      zCounts[wellIndex] = count;
      order.append('Z');
      break;
    case 1:
      tCounts[wellIndex] = count;
      order.append('T');
      break;
    default:
      break;
  }
}

private void populateCoreMetadata()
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

  bpp = new int[tiffs.length];
  core.clear();

  for (int series = 0; series < tiffs.length; series++) {
    CoreMetadata metadata = createCoreMetadata(series);
    core.add(metadata);
    bpp[series] = FormatTools.getBytesPerPixel(metadata.pixelType);
  }
}

private CoreMetadata createCoreMetadata(int series) {
  CoreMetadata metadata = new CoreMetadata();

  metadata.sizeZ = atLeastOne(wellInitialization.zCounts[series]);
  metadata.sizeC = atLeastOne(wellInitialization.cCounts[series]);
  metadata.sizeT = atLeastOne(wellInitialization.tCounts[series]);

  metadata.sizeX = tileWidth * tileCols;
  metadata.sizeY = tileHeight * tileRows;
  metadata.pixelType = readers[0][0].getPixelType();
  metadata.sizeC *= readers[0][0].getSizeC();
  metadata.rgb = readers[0][0].isRGB();
  metadata.littleEndian = readers[0][0].isLittleEndian();
  metadata.interleaved = readers[0][0].isInterleaved();
  metadata.indexed = readers[0][0].isIndexed();
  metadata.falseColor = readers[0][0].isFalseColor();
  metadata.dimensionOrder =
    completeDimensionOrder(wellInitialization.dimensionOrders[series]);

  metadata.imageCount =
    metadata.sizeZ * metadata.sizeT * wellInitialization.cCounts[series];
  metadata.imageCount = atLeastOne(metadata.imageCount);

  return metadata;
}

private int atLeastOne(int value) {
  return value == 0 ? 1 : value;
}

private String completeDimensionOrder(String order) {
  StringBuilder completed = new StringBuilder(order);
  appendMissingDimension(completed, 'Z');
  appendMissingDimension(completed, 'C');
  appendMissingDimension(completed, 'T');
  return completed.toString();
}

private void appendMissingDimension(StringBuilder order, char dimension) {
  if (order.indexOf(String.valueOf(dimension)) < 0) {
    order.append(dimension);
  }
}

private void populateAnalysisMetadata() throws IOException {
  if (resultFile == null ||
    getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM)
  {
    return;
  }

  String[] columns = null;
  List<String> rows = new ArrayList<>();
  boolean keyValueSection = true;
  int separatorCount = 0;

  String[] lines = DataTools.readFile(resultFile).split("\n");
  for (String rawLine : lines) {
    String line = rawLine.trim();
    if (line.isEmpty()) {
      continue;
    }

    if (line.startsWith("******") && line.endsWith("******")) {
      separatorCount++;
    }

    if (keyValueSection) {
      addKeyValueMetadata(line);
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
    addAnalysisTableMetadata(columns, rows);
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

private void addAnalysisTableMetadata(
  String[] columns, List<String> rows)
{
  for (String row : rows) {
    String[] values = row.split("\t");
    for (int column = 3; column < columns.length; column++) {
      addGlobalMeta(
        "Plate " + values[0] + ", Well " + values[2] + " " + columns[column],
        values[column]);

      if ("AreaCode".equals(columns[column])) {
        wellColumns =
          Integer.parseInt(values[column].replaceAll("\\D", ""));
      }
    }
  }
}

private void populateMetadataStore(DatasetLayout layout)
  throws FormatException, IOException
{
  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  int numberOfWells = tiffs.length;
  determineWellColumns(numberOfWells);
  populatePlateMetadata(store, numberOfWells);
  populateWellMetadata(store, numberOfWells);

  MetadataLevel level = getMetadataOptions().getMetadataLevel();
  if (level == MetadataLevel.MINIMUM) {
    return;
  }

  populateExtendedMetadata(store, layout, numberOfWells);

  roiFiles = collectRoiFiles();
  if (level != MetadataLevel.NO_OVERLAYS) {
    populateOverlayMetadata(store);
  }
}

private void determineWellColumns(int numberOfWells) {
  if (wellColumns != 0) {
    return;
  }

  if (numberOfWells == 96) {
    wellColumns = 12;
  }
  else if (numberOfWells == 384) {
    wellColumns = 24;
  }
  else {
    LOGGER.warn("Could not determine the plate dimensions.");
    wellColumns = 24;
  }
}

private void populatePlateMetadata(
  MetadataStore store, int numberOfWells)
{
  store.setPlateID(MetadataTools.createLSID("Plate", 0), 0);

  String acquisitionId =
    MetadataTools.createLSID("PlateAcquisition", 0, 0);
  store.setPlateAcquisitionID(acquisitionId, 0, 0);
  store.setPlateAcquisitionMaximumFieldCount(
    new PositiveInteger(1), 0, 0);

  int rows = numberOfWells >= wellColumns
    ? numberOfWells / wellColumns
    : 1;

  store.setPlateRows(new PositiveInteger(rows), 0);
  store.setPlateColumns(new PositiveInteger(wellColumns), 0);
}

private void populateWellMetadata(
  MetadataStore store, int numberOfWells)
{
  for (int well = 0; well < numberOfWells; well++) {
    int wellIndex = wellNumber[well];
    int row = wellIndex / wellColumns;
    int column = wellIndex % wellColumns;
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
}

private void populateExtendedMetadata(
  MetadataStore store, DatasetLayout layout, int numberOfWells)
  throws IOException
{
  String experimentId = MetadataTools.createLSID("Experiment", 0);
  store.setExperimentID(experimentId, 0);
  store.setExperimentType(
    MetadataTools.getExperimentType("Other"), 0);
  store.setExperimentDescription(layout.experiment.getName(), 0);

  store.setPlateColumnNamingConvention(
    MetadataTools.getNamingConvention("Number"), 0);
  store.setPlateRowNamingConvention(
    MetadataTools.getNamingConvention("Letter"), 0);

  parseTemplateFile(store);

  String displayPlateName = layout.plateName.substring(
    layout.plateName.indexOf('-') + 1);
  store.setPlateName(displayPlateName, 0);
  store.setPlateExternalIdentifier(displayPlateName, 0);

  String instrumentId = MetadataTools.createLSID("Instrument", 0);
  for (int well = 0; well < numberOfWells; well++) {
    store.setImageExperimentRef(experimentId, well);
    store.setInstrumentID(instrumentId, 0);
    store.setImageInstrumentRef(instrumentId, well);
  }
}

private List<AnalysisFile> collectRoiFiles() {
  List<AnalysisFile> files = new ArrayList<>();
  for (AnalysisFile analysisFile : analysisFiles) {
    String name = new Location(analysisFile.filename).getName();
    if (name.startsWith("Well") &&
      (name.endsWith("AllModesOverlay.tif") ||
        name.endsWith("overlay.tif")))
    {
      files.add(analysisFile);
    }
  }
  return files;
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
      nextRoi += parseMasks(store, position[0], nextRoi, file);
    }
  }
}

private int populateDetailRois(
  String file,
  int[] position,
  int nextRoi,
  MetadataStore store) throws IOException
{
  String[] lines = DataTools.readFile(file).split("\n");
  int header = findDetailHeader(lines);
  if (header >= lines.length) {
    return nextRoi;
  }

  List<String> columns = Arrays.asList(lines[header].split("\t"));
  for (int line = header + 1; line < lines.length; line++) {
    populateROI(
      columns,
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
  int index = 0;
  while (index < lines.length && !lines[index].startsWith("Label")) {
    index++;
  }
  return index;
}

private int populateAllModesOverlay(
  String file,
  int[] position,
  Color[] colors,
  int nextRoi,
  MetadataStore store) throws FormatException, IOException
{
  int channel = position[3];
  if (colors[channel] != null) {
    return nextRoi;
  }

  try {
    colors[channel] = getChannelColorFromFile(file);
  }
  catch (IOException e) {
    // Color metadata is optional.
  }

  if (colors[channel] == null) {
    return nextRoi;
  }

  for (int series = 0; series < getSeriesCount(); series++) {
    store.setChannelColor(colors[channel], series, channel);
  }

  if (channel == 0) {
    nextRoi += parseMasks(store, position[0], nextRoi, file);
  }
  return nextRoi;
}

private String[] sortedList(Location location, boolean noHidden) {
  String[] entries = noHidden ? location.list(true) : location.list();
  Arrays.sort(entries);
  return entries;
}

private WellInitialization wellInitialization;

private static final class DatasetLayout {
  private Location plate;
  private Location experiment;
  private String plateName;
  private int plateNumber;
  private List<String> wellDirectories;
}

private static final class WellInitialization {
  private final int[] zCounts;
  private final int[] cCounts;
  private final int[] tCounts;
  private final String[] dimensionOrders;

  private WellInitialization(
    int[] zCounts,
    int[] cCounts,
    int[] tCounts,
    String[] dimensionOrders)
  {
    this.zCounts = zCounts;
    this.cCounts = cCounts;
    this.tCounts = tCounts;
    this.dimensionOrders = dimensionOrders;
  }
}