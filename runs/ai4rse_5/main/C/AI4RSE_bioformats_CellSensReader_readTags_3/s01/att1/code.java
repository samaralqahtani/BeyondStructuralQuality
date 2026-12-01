private static final int TAG_HEADER_SIZE = 24;
private static final int DATA_FIELD_SIZE = 16;
private static final int TAG_COUNT_MASK = 0x0fffffff;
private static final int REAL_TYPE_MASK = 0x00ffffff;
private static final int EXTRA_TAG_FLAG = 0x08000000;
private static final int EXTENDED_FIELD_FLAG = 0x10000000;
private static final int ARRAY_FLAG = 0x20000000;
private static final int INLINE_DATA_FLAG = 0x40000000;
private static final int NEW_VOLUME_FLAG = 0x80000000;
private static final int END_TAG = -494804095;

private static final class TagField {
  private final int fieldType;
  private final int tag;
  private final long nextField;
  private final int dataSize;
  private final int realType;
  private final int secondTag;
  private final boolean extraTag;
  private final boolean extendedField;
  private final boolean inlineData;
  private final boolean array;
  private final boolean newVolume;

  private TagField(
    int fieldType, int tag, long nextField, int dataSize, int secondTag)
  {
    this.fieldType = fieldType;
    this.tag = tag;
    this.nextField = nextField;
    this.dataSize = dataSize;
    this.secondTag = secondTag;
    this.realType = fieldType & REAL_TYPE_MASK;
    this.extraTag = (fieldType & EXTRA_TAG_FLAG) != 0;
    this.extendedField = (fieldType & EXTENDED_FIELD_FLAG) != 0;
    this.inlineData = (fieldType & INLINE_DATA_FLAG) != 0;
    this.array = !inlineData && !extendedField &&
      (fieldType & ARRAY_FLAG) != 0;
    this.newVolume = (fieldType & NEW_VOLUME_FLAG) != 0;
  }
}

private void readTags(
  RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix)
{
  try {
    readTagContainer(vsi, populateMetadata, tagPrefix);
  }
  catch (Exception e) {
    LOGGER.debug("Failed to read all tags", e);
  }
}

private void readTagContainer(
  RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix)
  throws IOException, FormatException
{
  long containerStart = vsi.getFilePointer();
  if (containerStart + TAG_HEADER_SIZE >= vsi.length()) {
    return;
  }

  int tagCount = readTagHeader(vsi, containerStart);
  if (tagCount < 0 || tagCount > vsi.length()) {
    return;
  }

  LOGGER.debug("parsing {} tags from {}", tagCount, vsi.getFilePointer());

  for (int index = 0; index < tagCount; index++) {
    if (vsi.getFilePointer() + DATA_FIELD_SIZE >= vsi.length()) {
      break;
    }

    TagField field = readTagField(vsi, index);
    if (field.tag < 0) {
      skipInvalidTagData(vsi, field);
      return;
    }

    updateMetadataIndex(field.tag);
    ensureCurrentPyramid();

    String storedValue = processTag(
      vsi, field, populateMetadata, tagPrefix);

    if (inDimensionProperties) {
      updateDimensionOrdering(field.tag, storedValue);
    }

    if (!seekNextField(vsi, containerStart, field)) {
      return;
    }
  }
}

private int readTagHeader(RandomAccessInputStream vsi, long containerStart)
  throws IOException
{
  LOGGER.debug(
    "reading tag container data from {}", vsi.getFilePointer());

  int headerSize = vsi.readShort();
  int version = vsi.readShort();
  int volumeVersion = vsi.readInt();
  long dataFieldOffset = vsi.readLong();
  int flags = vsi.readInt();
  vsi.skipBytes(4);

  LOGGER.debug("  headerSize = {}", headerSize);
  LOGGER.debug("  version = {}", version);
  LOGGER.debug("  volumeVersion = {}", volumeVersion);
  LOGGER.debug("  dataFieldOffset = {}", dataFieldOffset);
  LOGGER.debug("  flags = {}", flags);

  long dataFieldPosition = containerStart + dataFieldOffset;
  if (dataFieldPosition < 0 || dataFieldPosition >= vsi.length()) {
    return -1;
  }

  vsi.seek(dataFieldPosition);
  return flags & TAG_COUNT_MASK;
}

private TagField readTagField(RandomAccessInputStream vsi, int index)
  throws IOException
{
  int fieldType = vsi.readInt();
  int tag = vsi.readInt();
  long nextField = vsi.readInt() & 0xffffffffL;
  int dataSize = vsi.readInt();
  int secondTag = (fieldType & EXTRA_TAG_FLAG) != 0 ? vsi.readInt() : -1;

  TagField field = new TagField(
    fieldType, tag, nextField, dataSize, secondTag);

  LOGGER.debug(
    "  tag #{}: fieldType={}, tag={}, nextField={}, dataSize={}",
    new Object[] {index, fieldType, tag, nextField, dataSize});
  LOGGER.debug("  inlineData = {}", field.inlineData);
  LOGGER.debug("  extraTag = {}", field.extraTag);
  LOGGER.debug("  extendedField = {}", field.extendedField);
  LOGGER.debug("  realType = {}", field.realType);

  return field;
}

private void skipInvalidTagData(
  RandomAccessInputStream vsi, TagField field) throws IOException
{
  if (!field.inlineData &&
    field.dataSize + vsi.getFilePointer() < vsi.length())
  {
    vsi.skipBytes(field.dataSize);
  }
}

private void updateMetadataIndex(int tag) {
  if (tag == EXTERNAL_FILE_PROPERTIES &&
    previousTag == IMAGE_FRAME_VOLUME)
  {
    metadataIndex++;
  }
  else if (tag == DOCUMENT_PROPERTIES || tag == SLIDE_PROPERTIES) {
    metadataIndex = -1;
  }
  previousTag = tag;
}

private void ensureCurrentPyramid() {
  while (metadataIndex >= pyramids.size()) {
    pyramids.add(new Pyramid());
  }
}

private String processTag(
  RandomAccessInputStream vsi, TagField field,
  boolean populateMetadata, String tagPrefix)
  throws IOException, FormatException
{
  if (field.extendedField && field.realType == NEW_VOLUME_HEADER) {
    readNewVolume(vsi, field, populateMetadata);
    return null;
  }

  if (field.extendedField &&
    (field.realType == PROPERTY_SET_VOLUME ||
      field.realType == NEW_MDIM_VOLUME_HEADER))
  {
    readPropertyVolume(vsi, field, tagPrefix);
    return null;
  }

  return readAndStoreValue(vsi, field, populateMetadata, tagPrefix);
}

private void readNewVolume(
  RandomAccessInputStream vsi, TagField field, boolean populateMetadata)
  throws IOException
{
  boolean dimensionVolume = field.tag == DIMENSION_DESCRIPTION_VOLUME;
  if (dimensionVolume) {
    dimensionTag = field.secondTag;
    inDimensionProperties = true;
  }

  try {
    long endPointer = vsi.getFilePointer() + field.dataSize;
    while (vsi.getFilePointer() < endPointer &&
      vsi.getFilePointer() < vsi.length())
    {
      long start = vsi.getFilePointer();
      readTags(
        vsi,
        populateMetadata || inDimensionProperties,
        getVolumeName(field.tag));

      if (vsi.getFilePointer() <= start) {
        break;
      }
    }
  }
  finally {
    if (dimensionVolume) {
      inDimensionProperties = false;
      foundChannelTag = false;
    }
  }
}

private void readPropertyVolume(
  RandomAccessInputStream vsi, TagField field, String tagPrefix)
{
  String nestedPrefix = tagPrefix;
  if (field.realType == NEW_MDIM_VOLUME_HEADER) {
    nestedPrefix = getVolumeName(field.tag);
    if (nestedPrefix.isEmpty()) {
      nestedPrefix = getPositionTagName(field.tag);
    }
  }

  readTags(vsi, field.tag != 2037, nestedPrefix);
}

private String getPositionTagName(int tag) {
  switch (tag) {
    case Z_START:
      return "Z start position";
    case Z_INCREMENT:
      return "Z increment";
    case Z_VALUE:
      return "Z value";
    default:
      return "";
  }
}

private String readAndStoreValue(
  RandomAccessInputStream vsi, TagField field,
  boolean populateMetadata, String tagPrefix)
  throws IOException
{
  String tagName = getTagName(field.tag);
  String value = field.inlineData ?
    String.valueOf(field.dataSize) : " ";

  Pyramid pyramid = currentPyramid();
  if (!field.inlineData && field.dataSize > 0) {
    value = readTagValue(vsi, field, tagPrefix, pyramid);
  }

  if (pyramid != null) {
    updatePyramidMetadata(pyramid, field.tag, value, tagPrefix);
  }

  value = normalizeGeneralValue(field.tag, value);
  storeOriginalMetadata(
    field.tag, tagName, value, tagPrefix, populateMetadata);

  return value;
}

private Pyramid currentPyramid() {
  return metadataIndex < 0 ? null : pyramids.get(metadataIndex);
}

private String readTagValue(
  RandomAccessInputStream vsi, TagField field,
  String tagPrefix, Pyramid pyramid) throws IOException
{
  switch (field.realType) {
    case CHAR:
    case UCHAR:
      return String.valueOf(vsi.read());

    case SHORT:
    case USHORT:
      return String.valueOf(vsi.readShort());

    case INT:
    case UINT:
    case DWORD:
    case FIELD_TYPE:
    case MEM_MODEL:
    case COLOR_SPACE:
      return String.valueOf(vsi.readInt());

    case LONG:
    case ULONG:
    case TIMESTAMP:
      return String.valueOf(vsi.readLong());

    case FLOAT:
      return String.valueOf(vsi.readFloat());

    case DOUBLE:
    case DATE:
      return String.valueOf(vsi.readDouble());

    case BOOLEAN:
      return Boolean.toString(vsi.readBoolean());

    case TCHAR:
    case UNICODE_TCHAR:
      return readStringValue(vsi, field, pyramid);

    case INT_2:
    case INT_INTERVAL:
    case INT_ARRAY_2:
    case INT_3:
    case INT_ARRAY_3:
    case INT_4:
    case INT_RECT:
    case INT_ARRAY_4:
    case INT_ARRAY_5:
    case DIM_INDEX_1:
    case DIM_INDEX_2:
    case VOLUME_INDEX:
    case PIXEL_INFO_TYPE:
      return readIntegerValues(vsi, field, pyramid);

    case COMPLEX:
    case DOUBLE_2:
    case DOUBLE_INTERVAL:
    case DOUBLE_ARRAY_2:
    case DOUBLE_3:
    case DOUBLE_ARRAY_3:
    case DOUBLE_4:
    case DOUBLE_RECT:
    case DOUBLE_2_2:
    case DOUBLE_3_3:
    case DOUBLE_4_4:
      return readDoubleValues(vsi, field, tagPrefix, pyramid);

    case RGB:
      return readColor(vsi, false);

    case BGR:
      return readColor(vsi, true);

    default:
      return " ";
  }
}

private String readStringValue(
  RandomAccessInputStream vsi, TagField field, Pyramid pyramid)
  throws IOException
{
  String value = DataTools.stripString(vsi.readString(field.dataSize));

  if (pyramid == null) {
    return value;
  }

  if (field.tag == CHANNEL_NAME) {
    pyramid.channelNames.add(value);
  }
  else if (field.tag == STACK_NAME &&
    !"0".equals(value) && pyramid.name == null)
  {
    pyramid.name = value;
  }

  return value;
}

private String readIntegerValues(
  RandomAccessInputStream vsi, TagField field, Pyramid pyramid)
  throws IOException
{
  int[] values = new int[field.dataSize / 4];
  for (int i = 0; i < values.length; i++) {
    values[i] = vsi.readInt();
  }

  if (pyramid != null) {
    updateIntegerArrayMetadata(pyramid, field.tag, values);
  }

  return formatValues(values);
}

private void updateIntegerArrayMetadata(
  Pyramid pyramid, int tag, int[] values)
{
  if (tag == IMAGE_BOUNDARY &&
    pyramid.width == null && values.length >= 4)
  {
    pyramid.width = values[2];
    pyramid.height = values[3];
  }
  else if (tag == TILE_ORIGIN && values.length >= 2) {
    pyramid.tileOriginX = values[0];
    pyramid.tileOriginY = values[1];
  }
}

private String readDoubleValues(
  RandomAccessInputStream vsi, TagField field,
  String tagPrefix, Pyramid pyramid) throws IOException
{
  double[] values = new double[field.dataSize / 8];
  for (int i = 0; i < values.length; i++) {
    values[i] = vsi.readDouble();
  }

  if (pyramid != null) {
    updateDoubleArrayMetadata(pyramid, field.tag, values);
  }

  if (isCalibrationFunction(field, tagPrefix, values)) {
    storeCalibrationMetadata(values);
  }

  return formatValues(values);
}

private void updateDoubleArrayMetadata(
  Pyramid pyramid, int tag, double[] values)
{
  if (values.length < 2) {
    return;
  }

  if (tag == RWC_FRAME_SCALE && pyramid.physicalSizeX == null) {
    pyramid.physicalSizeX = values[0];
    pyramid.physicalSizeY = values[1];
  }
  else if (tag == RWC_FRAME_ORIGIN && pyramid.originX == null) {
    pyramid.originX = values[0];
    pyramid.originY = values[1];
  }
}

private boolean isCalibrationFunction(
  TagField field, String tagPrefix, double[] values)
{
  return field.tag == VALUE &&
    "Calibration Function ".equals(tagPrefix) &&
    field.realType == DOUBLE_2 &&
    values.length >= 4 &&
    values.length % 2 == 0;
}

private void storeCalibrationMetadata(double[] values) {
  int pairCount = values.length / 2;
  double rawFirst = values[0];
  double calibratedFirst = values[1];
  double rawLast = values[2 * (pairCount - 1)];
  double calibratedLast = values[2 * (pairCount - 1) + 1];
  double rawRange = rawLast - rawFirst;

  if (Math.abs(rawRange) <= Constants.EPSILON) {
    return;
  }

  double slope = (calibratedLast - calibratedFirst) / rawRange;
  addGlobalMeta("Calibration Function Slope", slope);
  addGlobalMeta("Calibration Function Origin", calibratedFirst);
  addGlobalMeta("Calibration Function Final", calibratedLast);
  addGlobalMeta("Calibration Function NPoints", pairCount);
}

private String readColor(RandomAccessInputStream vsi, boolean bgr)
  throws IOException
{
  int first = vsi.read();
  int green = vsi.read();
  int third = vsi.read();
  int red = bgr ? third : first;
  int blue = bgr ? first : third;

  return "red = " + red + ", green = " + green + ", blue = " + blue;
}

private String formatValues(int[] values) {
  StringBuilder result = new StringBuilder();
  if (values.length > 1) {
    result.append('(');
  }

  for (int i = 0; i < values.length; i++) {
    if (i > 0) {
      result.append(", ");
    }
    result.append(values[i]);
  }

  if (values.length > 1) {
    result.append(')');
  }
  return result.toString();
}

private String formatValues(double[] values) {
  StringBuilder result = new StringBuilder();
  if (values.length > 1) {
    result.append('(');
  }

  for (int i = 0; i < values.length; i++) {
    if (i > 0) {
      result.append(", ");
    }
    result.append(values[i]);
  }

  if (values.length > 1) {
    result.append(')');
  }
  return result.toString();
}

private void updatePyramidMetadata(
  Pyramid pyramid, int tag, String value, String tagPrefix)
{
  try {
    if (updateDeviceMetadata(pyramid, tag, value)) {
      return;
    }
    if (updateAcquisitionMetadata(pyramid, tag, value, tagPrefix)) {
      return;
    }
    if (updateObjectiveMetadata(pyramid, tag, value)) {
      return;
    }
    if (updateCameraMetadata(pyramid, tag, value)) {
      return;
    }
    updateDimensionValueMetadata(pyramid, tag, value, tagPrefix);
  }
  catch (NumberFormatException e) {
    LOGGER.debug("Could not parse tag " + tag, e);
  }
}

private boolean updateDeviceMetadata(
  Pyramid pyramid, int tag, String value)
{
  if (tag == DEVICE_SUBTYPE) {
    pyramid.deviceTypes.add(getDeviceSubtype(value));
  }
  else if (tag == DEVICE_ID) {
    pyramid.deviceIDs.add(value);
  }
  else if (tag == DEVICE_NAME) {
    pyramid.deviceNames.add(value);
  }
  else if (tag == DEVICE_MANUFACTURER) {
    pyramid.deviceManufacturers.add(value);
  }
  else {
    return false;
  }
  return true;
}

private boolean updateAcquisitionMetadata(
  Pyramid pyramid, int tag, String value, String tagPrefix)
{
  if (tag == STACK_TYPE) {
    return true;
  }
  if (tag == EXPOSURE_TIME && tagPrefix.isEmpty()) {
    pyramid.exposureTimes.add(Long.parseLong(value));
  }
  else if (tag == EXPOSURE_TIME) {
    pyramid.defaultExposureTime = Long.parseLong(value);
    pyramid.otherExposureTimes.add(pyramid.defaultExposureTime);
  }
  else if (tag == CREATION_TIME && pyramid.acquisitionTime == null) {
    pyramid.acquisitionTime = Long.parseLong(value);
  }
  else if (tag == BIT_DEPTH) {
    pyramid.bitDepth = Integer.parseInt(value);
  }
  else if (tag == DEFAULT_BACKGROUND_COLOR) {
    pyramid.fillColor = Byte.parseByte(value);
  }
  else {
    return false;
  }
  return true;
}

private boolean updateObjectiveMetadata(
  Pyramid pyramid, int tag, String value)
{
  if (tag == REFRACTIVE_INDEX) {
    pyramid.refractiveIndex = DataTools.parseDouble(value);
  }
  else if (tag == OBJECTIVE_MAG) {
    pyramid.magnification = DataTools.parseDouble(value);
  }
  else if (tag == NUMERICAL_APERTURE) {
    pyramid.numericalAperture = DataTools.parseDouble(value);
  }
  else if (tag == WORKING_DISTANCE) {
    pyramid.workingDistance = DataTools.parseDouble(value);
  }
  else if (tag == OBJECTIVE_NAME) {
    pyramid.objectiveNames.add(value);
  }
  else if (tag == OBJECTIVE_TYPE) {
    pyramid.objectiveTypes.add(Integer.parseInt(value));
  }
  else {
    return false;
  }
  return true;
}

private boolean updateCameraMetadata(
  Pyramid pyramid, int tag, String value)
{
  if (tag == X_BINNING) {
    pyramid.binningX = Integer.parseInt(value);
  }
  else if (tag == Y_BINNING) {
    pyramid.binningY = Integer.parseInt(value);
  }
  else if (tag == CAMERA_GAIN) {
    pyramid.gain = DataTools.parseDouble(value);
  }
  else if (tag == CAMERA_OFFSET) {
    pyramid.offset = DataTools.parseDouble(value);
  }
  else if (tag == RED_GAIN) {
    pyramid.redGain = DataTools.parseDouble(value);
  }
  else if (tag == GREEN_GAIN) {
    pyramid.greenGain = DataTools.parseDouble(value);
  }
  else if (tag == BLUE_GAIN) {
    pyramid.blueGain = DataTools.parseDouble(value);
  }
  else if (tag == RED_OFFSET) {
    pyramid.redOffset = DataTools.parseDouble(value);
  }
  else if (tag == GREEN_OFFSET) {
    pyramid.greenOffset = DataTools.parseDouble(value);
  }
  else if (tag == BLUE_OFFSET) {
    pyramid.blueOffset = DataTools.parseDouble(value);
  }
  else {
    return false;
  }
  return true;
}

private void updateDimensionValueMetadata(
  Pyramid pyramid, int tag, String value, String tagPrefix)
{
  if (tag != VALUE) {
    return;
  }

  double parsedValue = DataTools.parseDouble(value);
  if ("Channel Wavelength ".equals(tagPrefix)) {
    pyramid.channelWavelengths.add(parsedValue);
  }
  else if (tagPrefix.startsWith("Objective Working Distance")) {
    pyramid.workingDistance = parsedValue;
  }
  else if ("Z start position".equals(tagPrefix)) {
    pyramid.zStart = parsedValue;
  }
  else if ("Z increment".equals(tagPrefix)) {
    pyramid.zIncrement = parsedValue;
  }
  else if ("Z value".equals(tagPrefix)) {
    pyramid.zValues.add(parsedValue);
  }
  else if ("Timestamp ".equals(tagPrefix)) {
    pyramid.tValues.add(parsedValue);
  }
}

private String normalizeGeneralValue(int tag, String value) {
  if (tag == STACK_TYPE) {
    value = getStackType(value);
  }
  else if (tag == DEVICE_SUBTYPE) {
    value = getDeviceSubtype(value);
  }

  if (tag == DOCUMENT_TIME || tag == CREATION_TIME) {
    value = DateTools.convertDate(
      Long.parseLong(value) * 1000, DateTools.UNIX);
  }

  if (tag == HAS_EXTERNAL_FILE) {
    expectETS = Integer.parseInt(value) == 1;
  }

  return value;
}

private void storeOriginalMetadata(
  int tag, String tagName, String value,
  String tagPrefix, boolean populateMetadata)
{
  if (tagName == null || !populateMetadata) {
    return;
  }

  String metadataName = tagPrefix + tagName;
  if (metadataIndex >= 0) {
    addMetaList(
      metadataName, value,
      pyramids.get(metadataIndex).originalMetadata);
  }
  else if (tag != VALUE || !tagPrefix.isEmpty()) {
    addGlobalMetaList(metadataName, value);
  }

  if ("Channel Wavelength Value".equals(metadataName)) {
    channelCount++;
  }
  else if ("Z valueValue".equals(metadataName)) {
    zCount++;
  }
}

private void updateDimensionOrdering(int tag, String storedValue)
  throws FormatException
{
  Pyramid pyramid = pyramids.get(metadataIndex);

  if (tag == Z_START) {
    addDimensionIfAbsent(pyramid, "Z");
  }
  else if (tag == TIME_START || tag == DIMENSION_VALUE_ID) {
    addDimensionIfAbsent(pyramid, "T");
  }
  else if (tag == LAMBDA_START) {
    addDimensionIfAbsent(pyramid, "L");
  }
  else if (tag == CHANNEL_PROPERTIES) {
    if (foundChannelTag) {
      addDimensionIfAbsent(pyramid, "C");
    }
    else {
      foundChannelTag = true;
    }
  }
  else if (tag == DIMENSION_MEANING && storedValue != null) {
    addDimensionMeaning(pyramid, storedValue);
  }
}

private void addDimensionIfAbsent(Pyramid pyramid, String dimension) {
  if (!pyramid.dimensionOrdering.containsValue(dimensionTag)) {
    pyramid.dimensionOrdering.put(dimension, dimensionTag);
  }
}

private void addDimensionMeaning(Pyramid pyramid, String storedValue)
  throws FormatException
{
  final int dimension;
  try {
    dimension = Integer.parseInt(storedValue);
  }
  catch (NumberFormatException e) {
    throw new FormatException("Invalid dimension: " + storedValue);
  }

  switch (dimension) {
    case Z:
      pyramid.dimensionOrdering.put("Z", dimensionTag);
      break;
    case T:
      pyramid.dimensionOrdering.put("T", dimensionTag);
      break;
    case LAMBDA:
      pyramid.dimensionOrdering.put("L", dimensionTag);
      break;
    case C:
      pyramid.dimensionOrdering.put("C", dimensionTag);
      break;
    case PHASE:
      pyramid.dimensionOrdering.put("P", dimensionTag);
      break;
    default:
      throw new FormatException("Invalid dimension: " + dimension);
  }
}

private boolean seekNextField(
  RandomAccessInputStream vsi, long containerStart, TagField field)
  throws IOException
{
  if (field.nextField == 0 || field.tag == END_TAG) {
    long endPosition = containerStart + field.dataSize + 32;
    if (endPosition >= 0 && endPosition < vsi.length()) {
      vsi.seek(endPosition);
    }
    return false;
  }

  long nextPosition = containerStart + field.nextField;
  if (nextPosition < 0 || nextPosition >= vsi.length()) {
    return false;
  }

  vsi.seek(nextPosition);
  return true;
}