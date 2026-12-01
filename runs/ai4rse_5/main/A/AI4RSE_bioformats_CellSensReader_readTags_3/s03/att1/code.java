private void readTags(
    RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix)
{
  try {
    long containerStart = vsi.getFilePointer();
    TagContainerHeader header = readTagContainerHeader(vsi, containerStart);
    if (header == null || !seekToTagData(vsi, containerStart, header)) {
      return;
    }

    LOGGER.debug("parsing {} tags from {}", header.tagCount, vsi.getFilePointer());

    for (int index = 0; index < header.tagCount; index++) {
      if (!hasRemaining(vsi, 16)) {
        break;
      }

      TagField field = readTagField(vsi, index);
      if (field.tag < 0) {
        skipInvalidTagData(vsi, field);
        return;
      }

      updateMetadataIndex(field.tag);
      Pyramid pyramid = getCurrentPyramid();
      String storedValue = processTagField(
        vsi, field, pyramid, populateMetadata, tagPrefix);

      updateDimensionOrdering(field.tag, storedValue);

      if (shouldEndContainer(field)) {
        seekAfterContainer(vsi, containerStart, field.dataSize);
        return;
      }

      if (!seekToNextField(vsi, containerStart, field.nextField)) {
        break;
      }
    }
  }
  catch (Exception e) {
    LOGGER.debug("Failed to read all tags", e);
  }
}

private TagContainerHeader readTagContainerHeader(
    RandomAccessInputStream vsi, long containerStart) throws Exception
{
  if (!hasRemaining(vsi, 24)) {
    return null;
  }

  LOGGER.debug("reading tag container data from {}", containerStart);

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

  return new TagContainerHeader(dataFieldOffset, flags & 0x0fffffff);
}

private boolean seekToTagData(
    RandomAccessInputStream vsi, long containerStart, TagContainerHeader header)
  throws Exception
{
  if (header.tagCount > vsi.length()) {
    return false;
  }

  Long offset = safeAdd(containerStart, header.dataFieldOffset);
  if (offset == null || offset < 0 || offset >= vsi.length()) {
    return false;
  }

  vsi.seek(offset);
  return true;
}

private TagField readTagField(RandomAccessInputStream vsi, int index)
  throws Exception
{
  int fieldType = vsi.readInt();
  int tag = vsi.readInt();
  long nextField = vsi.readInt() & 0xffffffffL;
  int dataSize = vsi.readInt();

  TagField field = new TagField(
    fieldType,
    tag,
    nextField,
    dataSize,
    (fieldType & 0x08000000) != 0,
    (fieldType & 0x10000000) != 0,
    (fieldType & 0x40000000) != 0,
    fieldType & 0x00ffffff);

  if (field.extraTag) {
    field.secondTag = vsi.readInt();
  }

  LOGGER.debug(
    "  tag #{}: fieldType={}, tag={}, nextField={}, dataSize={}",
    new Object[] {index, fieldType, tag, nextField, dataSize});
  LOGGER.debug("  inlineData = {}", field.inlineData);
  LOGGER.debug("  extraTag = {}", field.extraTag);
  LOGGER.debug("  extendedField = {}", field.extendedField);
  LOGGER.debug("  realType = {}", field.realType);

  return field;
}

private void skipInvalidTagData(RandomAccessInputStream vsi, TagField field)
  throws Exception
{
  if (field.inlineData || field.dataSize < 0) {
    return;
  }

  Long end = safeAdd(vsi.getFilePointer(), field.dataSize);
  if (end != null && end < vsi.length()) {
    vsi.skipBytes(field.dataSize);
  }
}

private void updateMetadataIndex(int tag) {
  if (tag == EXTERNAL_FILE_PROPERTIES && previousTag == IMAGE_FRAME_VOLUME) {
    metadataIndex++;
  }
  else if (tag == DOCUMENT_PROPERTIES || tag == SLIDE_PROPERTIES) {
    metadataIndex = -1;
  }

  previousTag = tag;

  while (metadataIndex >= pyramids.size()) {
    pyramids.add(new Pyramid());
  }
}

private Pyramid getCurrentPyramid() {
  return metadataIndex < 0 ? null : pyramids.get(metadataIndex);
}

private String processTagField(
    RandomAccessInputStream vsi,
    TagField field,
    Pyramid pyramid,
    boolean populateMetadata,
    String tagPrefix) throws Exception
{
  if (field.extendedField && field.realType == NEW_VOLUME_HEADER) {
    processNewVolume(vsi, field, populateMetadata);
    return null;
  }

  if (field.extendedField &&
      (field.realType == PROPERTY_SET_VOLUME ||
       field.realType == NEW_MDIM_VOLUME_HEADER))
  {
    processPropertyVolume(vsi, field, tagPrefix);
    return null;
  }

  return processValueField(
    vsi, field, pyramid, populateMetadata, tagPrefix);
}

private void processNewVolume(
    RandomAccessInputStream vsi, TagField field, boolean populateMetadata)
  throws Exception
{
  boolean dimensionVolume = field.tag == DIMENSION_DESCRIPTION_VOLUME;
  if (dimensionVolume) {
    dimensionTag = field.secondTag;
    inDimensionProperties = true;
  }

  Long calculatedEnd = safeAdd(vsi.getFilePointer(), field.dataSize);
  long endPointer = calculatedEnd == null ? vsi.length() : calculatedEnd;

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

  if (dimensionVolume) {
    inDimensionProperties = false;
    foundChannelTag = false;
  }
}

private void processPropertyVolume(
    RandomAccessInputStream vsi, TagField field, String tagPrefix)
{
  String nestedPrefix = field.realType == NEW_MDIM_VOLUME_HEADER
    ? getVolumeName(field.tag)
    : tagPrefix;

  if (nestedPrefix.isEmpty() && field.realType == NEW_MDIM_VOLUME_HEADER) {
    nestedPrefix = getDimensionValuePrefix(field.tag);
  }

  readTags(vsi, field.tag != 2037, nestedPrefix);
}

private String getDimensionValuePrefix(int tag) {
  if (tag == Z_START) {
    return "Z start position";
  }
  if (tag == Z_INCREMENT) {
    return "Z increment";
  }
  if (tag == Z_VALUE) {
    return "Z value";
  }
  return "";
}

private String processValueField(
    RandomAccessInputStream vsi,
    TagField field,
    Pyramid pyramid,
    boolean populateMetadata,
    String tagPrefix) throws Exception
{
  String tagName = getTagName(field.tag);
  String value = field.inlineData ? String.valueOf(field.dataSize) : " ";

  if (!field.inlineData && field.dataSize > 0) {
    value = readTagValue(vsi, field, pyramid, tagPrefix, value);
  }

  updatePyramidMetadata(field.tag, value, pyramid, tagPrefix);
  value = normalizeSpecialValue(field.tag, value);
  storeTagMetadata(
    field.tag, tagName, value, populateMetadata, tagPrefix);

  return value;
}

private String readTagValue(
    RandomAccessInputStream vsi,
    TagField field,
    Pyramid pyramid,
    String tagPrefix,
    String defaultValue) throws Exception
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
      return readDoubleValues(vsi, field, pyramid, tagPrefix);

    case RGB:
      return readColor(vsi, false);

    case BGR:
      return readColor(vsi, true);

    default:
      return defaultValue;
  }
}

private String readStringValue(
    RandomAccessInputStream vsi, TagField field, Pyramid pyramid)
  throws Exception
{
  String value = DataTools.stripString(vsi.readString(field.dataSize));

  if (field.tag == CHANNEL_NAME && pyramid != null) {
    pyramid.channelNames.add(value);
  }
  else if (field.tag == STACK_NAME &&
           !"0".equals(value) &&
           pyramid != null &&
           pyramid.name == null)
  {
    pyramid.name = value;
  }

  return value;
}

private String readIntegerValues(
    RandomAccessInputStream vsi, TagField field, Pyramid pyramid)
  throws Exception
{
  int[] values = new int[field.dataSize / 4];
  StringBuilder text = new StringBuilder();

  appendOpeningDelimiter(text, values.length);
  for (int i = 0; i < values.length; i++) {
    values[i] = vsi.readInt();
    appendValue(text, values[i], i, values.length);
  }
  appendClosingDelimiter(text, values.length);

  updateIntegerGeometry(field.tag, values, pyramid);
  return text.toString();
}

private void updateIntegerGeometry(int tag, int[] values, Pyramid pyramid) {
  if (pyramid == null) {
    return;
  }

  if (tag == IMAGE_BOUNDARY &&
      pyramid.width == null &&
      values.length >= 4)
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
    RandomAccessInputStream vsi,
    TagField field,
    Pyramid pyramid,
    String tagPrefix) throws Exception
{
  double[] values = new double[field.dataSize / 8];
  StringBuilder text = new StringBuilder();

  appendOpeningDelimiter(text, values.length);
  for (int i = 0; i < values.length; i++) {
    values[i] = vsi.readDouble();
    appendValue(text, values[i], i, values.length);
  }
  appendClosingDelimiter(text, values.length);

  updateDoubleGeometry(field.tag, values, pyramid);
  addCalibrationMetadata(field, values, tagPrefix);

  return text.toString();
}

private void updateDoubleGeometry(
    int tag, double[] values, Pyramid pyramid)
{
  if (pyramid == null || values.length < 2) {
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

private void addCalibrationMetadata(
    TagField field, double[] values, String tagPrefix)
{
  if (field.tag != VALUE ||
      field.realType != DOUBLE_2 ||
      !"Calibration Function ".equals(tagPrefix) ||
      values.length < 4 ||
      values.length % 2 != 0)
  {
    return;
  }

  int pairCount = values.length / 2;
  double rawFirst = values[0];
  double calibratedFirst = values[1];
  double rawLast = values[2 * (pairCount - 1)];
  double calibratedLast = values[2 * (pairCount - 1) + 1];
  double rawRange = rawLast - rawFirst;

  if (Math.abs(rawRange) <= Constants.EPSILON) {
    return;
  }

  addGlobalMeta(
    "Calibration Function Slope",
    (calibratedLast - calibratedFirst) / rawRange);
  addGlobalMeta("Calibration Function Origin", calibratedFirst);
  addGlobalMeta("Calibration Function Final", calibratedLast);
  addGlobalMeta("Calibration Function NPoints", pairCount);
}

private String readColor(RandomAccessInputStream vsi, boolean bgr)
  throws Exception
{
  int first = vsi.read();
  int green = vsi.read();
  int third = vsi.read();
  int red = bgr ? third : first;
  int blue = bgr ? first : third;

  return "red = " + red + ", green = " + green + ", blue = " + blue;
}

private void appendOpeningDelimiter(StringBuilder text, int valueCount) {
  if (valueCount > 1) {
    text.append('(');
  }
}

private void appendClosingDelimiter(StringBuilder text, int valueCount) {
  if (valueCount > 1) {
    text.append(')');
  }
}

private void appendValue(
    StringBuilder text, Object value, int index, int valueCount)
{
  text.append(value);
  if (index < valueCount - 1) {
    text.append(", ");
  }
}

private void updatePyramidMetadata(
    int tag, String value, Pyramid pyramid, String tagPrefix)
{
  if (pyramid == null) {
    return;
  }

  try {
    if (updateDeviceMetadata(tag, value, pyramid)) {
      return;
    }
    if (updateAcquisitionMetadata(tag, value, pyramid, tagPrefix)) {
      return;
    }
    if (updateObjectiveMetadata(tag, value, pyramid)) {
      return;
    }
    if (updateCameraMetadata(tag, value, pyramid)) {
      return;
    }
    updateDimensionValueMetadata(tag, value, pyramid, tagPrefix);
  }
  catch (NumberFormatException e) {
    LOGGER.debug("Could not parse tag " + tag, e);
  }
}

private boolean updateDeviceMetadata(
    int tag, String value, Pyramid pyramid)
{
  if (tag == STACK_TYPE) {
    getStackType(value);
  }
  else if (tag == DEVICE_SUBTYPE) {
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
    int tag, String value, Pyramid pyramid, String tagPrefix)
{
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
  else {
    return false;
  }
  return true;
}

private boolean updateObjectiveMetadata(
    int tag, String value, Pyramid pyramid)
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
    int tag, String value, Pyramid pyramid)
{
  if (tag == BIT_DEPTH) {
    pyramid.bitDepth = Integer.parseInt(value);
  }
  else if (tag == X_BINNING) {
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
  else if (tag == DEFAULT_BACKGROUND_COLOR) {
    pyramid.fillColor = Byte.parseByte(value);
  }
  else {
    return false;
  }
  return true;
}

private void updateDimensionValueMetadata(
    int tag, String value, Pyramid pyramid, String tagPrefix)
{
  if (tag != VALUE) {
    return;
  }

  if ("Channel Wavelength ".equals(tagPrefix)) {
    pyramid.channelWavelengths.add(DataTools.parseDouble(value));
  }
  else if (tagPrefix.startsWith("Objective Working Distance")) {
    pyramid.workingDistance = DataTools.parseDouble(value);
  }
  else if ("Z start position".equals(tagPrefix)) {
    pyramid.zStart = DataTools.parseDouble(value);
  }
  else if ("Z increment".equals(tagPrefix)) {
    pyramid.zIncrement = DataTools.parseDouble(value);
  }
  else if ("Z value".equals(tagPrefix)) {
    pyramid.zValues.add(DataTools.parseDouble(value));
  }
  else if ("Timestamp ".equals(tagPrefix)) {
    pyramid.tValues.add(DataTools.parseDouble(value));
  }
}

private String normalizeSpecialValue(int tag, String value) {
  if (tag == STACK_TYPE) {
    value = getStackType(value);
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

private void storeTagMetadata(
    int tag,
    String tagName,
    String value,
    boolean populateMetadata,
    String tagPrefix)
{
  if (tagName == null || !populateMetadata) {
    return;
  }

  String metadataName = tagPrefix + tagName;
  if (metadataIndex >= 0) {
    addMetaList(
      metadataName,
      value,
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
  if (!inDimensionProperties || metadataIndex < 0) {
    return;
  }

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
  else if (tag == CHANNEL_PROPERTIES && foundChannelTag) {
    addDimensionIfAbsent(pyramid, "C");
  }
  else if (tag == CHANNEL_PROPERTIES) {
    foundChannelTag = true;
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

  if (dimension == Z) {
    pyramid.dimensionOrdering.put("Z", dimensionTag);
  }
  else if (dimension == T) {
    pyramid.dimensionOrdering.put("T", dimensionTag);
  }
  else if (dimension == LAMBDA) {
    pyramid.dimensionOrdering.put("L", dimensionTag);
  }
  else if (dimension == C) {
    pyramid.dimensionOrdering.put("C", dimensionTag);
  }
  else if (dimension == PHASE) {
    pyramid.dimensionOrdering.put("P", dimensionTag);
  }
  else {
    throw new FormatException("Invalid dimension: " + dimension);
  }
}

private boolean shouldEndContainer(TagField field) {
  return field.nextField == 0 || field.tag == -494804095;
}

private void seekAfterContainer(
    RandomAccessInputStream vsi, long containerStart, int dataSize)
  throws Exception
{
  Long dataEnd = safeAdd(containerStart, dataSize);
  Long destination = dataEnd == null ? null : safeAdd(dataEnd, 32);

  if (dataEnd != null &&
      destination != null &&
      dataEnd >= 0 &&
      destination < vsi.length())
  {
    vsi.seek(destination);
  }
}

private boolean seekToNextField(
    RandomAccessInputStream vsi, long containerStart, long nextField)
  throws Exception
{
  Long destination = safeAdd(containerStart, nextField);
  if (destination == null ||
      destination < 0 ||
      destination >= vsi.length())
  {
    return false;
  }

  vsi.seek(destination);
  return true;
}

private boolean hasRemaining(RandomAccessInputStream vsi, long byteCount)
  throws Exception
{
  long pointer = vsi.getFilePointer();
  Long end = safeAdd(pointer, byteCount);
  return end != null && end < vsi.length();
}

private Long safeAdd(long left, long right) {
  if (right > 0 && left > Long.MAX_VALUE - right) {
    return null;
  }
  if (right < 0 && left < Long.MIN_VALUE - right) {
    return null;
  }
  return left + right;
}

private static final class TagContainerHeader {
  private final long dataFieldOffset;
  private final int tagCount;

  private TagContainerHeader(long dataFieldOffset, int tagCount) {
    this.dataFieldOffset = dataFieldOffset;
    this.tagCount = tagCount;
  }
}

private static final class TagField {
  private final int fieldType;
  private final int tag;
  private final long nextField;
  private final int dataSize;
  private final boolean extraTag;
  private final boolean extendedField;
  private final boolean inlineData;
  private final int realType;
  private int secondTag = -1;

  private TagField(
      int fieldType,
      int tag,
      long nextField,
      int dataSize,
      boolean extraTag,
      boolean extendedField,
      boolean inlineData,
      int realType)
  {
    this.fieldType = fieldType;
    this.tag = tag;
    this.nextField = nextField;
    this.dataSize = dataSize;
    this.extraTag = extraTag;
    this.extendedField = extendedField;
    this.inlineData = inlineData;
    this.realType = realType;
  }
}