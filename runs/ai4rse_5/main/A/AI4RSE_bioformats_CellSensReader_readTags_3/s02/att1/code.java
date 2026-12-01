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
  throws Exception
{
  long containerStart = vsi.getFilePointer();
  if (!hasBytes(vsi, containerStart, 24)) {
    return;
  }

  int tagCount = readTagHeader(vsi, containerStart);
  if (tagCount < 0 || tagCount > vsi.length()) {
    return;
  }

  LOGGER.debug("parsing {} tags from {}", tagCount, vsi.getFilePointer());

  for (int i = 0; i < tagCount; i++) {
    if (!hasBytes(vsi, vsi.getFilePointer(), 16)) {
      break;
    }

    TagField field = readTagField(vsi, i);
    if (!prepareTag(vsi, field)) {
      return;
    }

    Pyramid pyramid = currentPyramid();
    String storedValue = processTag(
      vsi, field, pyramid, populateMetadata, tagPrefix);

    updateDimensionOrdering(field.tag, storedValue);

    if (moveToNextField(vsi, containerStart, field)) {
      return;
    }
  }
}

private int readTagHeader(RandomAccessInputStream vsi, long containerStart)
  throws Exception
{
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

  long dataFieldPosition = safeAdd(containerStart, dataFieldOffset);
  if (dataFieldPosition < 0 || dataFieldPosition >= vsi.length()) {
    return -1;
  }

  vsi.seek(dataFieldPosition);
  return flags & 0x0fffffff;
}

private TagField readTagField(RandomAccessInputStream vsi, int index)
  throws Exception
{
  int fieldType = vsi.readInt();
  int tag = vsi.readInt();
  long nextField = vsi.readInt() & 0xffffffffL;
  int dataSize = vsi.readInt();

  TagField field = new TagField(fieldType, tag, nextField, dataSize);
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

private boolean prepareTag(RandomAccessInputStream vsi, TagField field)
  throws Exception
{
  if (field.tag < 0) {
    long end = safeAdd(vsi.getFilePointer(), field.dataSize);
    if (!field.inlineData && field.dataSize >= 0 && end < vsi.length()) {
      vsi.skipBytes(field.dataSize);
    }
    return false;
  }

  if (field.tag == EXTERNAL_FILE_PROPERTIES &&
      previousTag == IMAGE_FRAME_VOLUME)
  {
    metadataIndex++;
  }
  else if (field.tag == DOCUMENT_PROPERTIES ||
           field.tag == SLIDE_PROPERTIES)
  {
    metadataIndex = -1;
  }

  previousTag = field.tag;

  while (metadataIndex >= pyramids.size()) {
    pyramids.add(new Pyramid());
  }
  return true;
}

private Pyramid currentPyramid() {
  return metadataIndex < 0 ? null : pyramids.get(metadataIndex);
}

private String processTag(
  RandomAccessInputStream vsi,
  TagField field,
  Pyramid pyramid,
  boolean populateMetadata,
  String tagPrefix) throws Exception
{
  if (field.extendedField && field.realType == NEW_VOLUME_HEADER) {
    readNestedVolume(vsi, field, populateMetadata);
    return null;
  }

  if (field.extendedField &&
      (field.realType == PROPERTY_SET_VOLUME ||
       field.realType == NEW_MDIM_VOLUME_HEADER))
  {
    readPropertyVolume(vsi, field, tagPrefix);
    return null;
  }

  return readTagValue(
    vsi, field, pyramid, populateMetadata, tagPrefix);
}

private void readNestedVolume(
  RandomAccessInputStream vsi, TagField field, boolean populateMetadata)
  throws Exception
{
  boolean dimensionVolume = field.tag == DIMENSION_DESCRIPTION_VOLUME;
  if (dimensionVolume) {
    dimensionTag = field.secondTag;
    inDimensionProperties = true;
  }

  long endPointer = safeAdd(vsi.getFilePointer(), field.dataSize);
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

private void readPropertyVolume(
  RandomAccessInputStream vsi, TagField field, String tagPrefix)
{
  String nestedPrefix = field.realType == NEW_MDIM_VOLUME_HEADER
    ? getVolumeName(field.tag)
    : tagPrefix;

  if (field.realType == NEW_MDIM_VOLUME_HEADER &&
      (nestedPrefix == null || nestedPrefix.isEmpty()))
  {
    nestedPrefix = getDimensionValuePrefix(field.tag);
  }

  readTags(vsi, field.tag != 2037, nestedPrefix);
}

private String getDimensionValuePrefix(int tag) {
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

private String readTagValue(
  RandomAccessInputStream vsi,
  TagField field,
  Pyramid pyramid,
  boolean populateMetadata,
  String tagPrefix) throws Exception
{
  String tagName = getTagName(field.tag);
  String value = field.inlineData ? String.valueOf(field.dataSize) : " ";

  if (!field.inlineData && field.dataSize > 0) {
    value = readTypedValue(vsi, field, pyramid, tagPrefix);
  }

  if (metadataIndex >= 0) {
    updatePyramidMetadata(pyramid, field.tag, value, tagPrefix);
  }

  value = normalizeValue(field.tag, value);
  updateReaderState(field.tag, value);
  storeMetadata(
    field.tag, tagName, value, populateMetadata, tagPrefix);

  return value;
}

private String readTypedValue(
  RandomAccessInputStream vsi,
  TagField field,
  Pyramid pyramid,
  String tagPrefix) throws Exception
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
      return readIntArrayValue(vsi, field, pyramid);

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
      return readDoubleArrayValue(vsi, field, pyramid, tagPrefix);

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
  throws Exception
{
  String value = DataTools.stripString(vsi.readString(field.dataSize));

  if (pyramid == null) {
    return value;
  }

  if (field.tag == CHANNEL_NAME) {
    pyramid.channelNames.add(value);
  }
  else if (field.tag == STACK_NAME &&
           !"0".equals(value) &&
           pyramid.name == null)
  {
    pyramid.name = value;
  }

  return value;
}

private String readIntArrayValue(
  RandomAccessInputStream vsi, TagField field, Pyramid pyramid)
  throws Exception
{
  int[] values = new int[field.dataSize / 4];
  for (int i = 0; i < values.length; i++) {
    values[i] = vsi.readInt();
  }

  if (pyramid != null) {
    if (field.tag == IMAGE_BOUNDARY &&
        pyramid.width == null &&
        values.length >= 4)
    {
      pyramid.width = values[2];
      pyramid.height = values[3];
    }
    else if (field.tag == TILE_ORIGIN && values.length >= 2) {
      pyramid.tileOriginX = values[0];
      pyramid.tileOriginY = values[1];
    }
  }

  return formatArray(values);
}

private String readDoubleArrayValue(
  RandomAccessInputStream vsi,
  TagField field,
  Pyramid pyramid,
  String tagPrefix) throws Exception
{
  double[] values = new double[field.dataSize / 8];
  for (int i = 0; i < values.length; i++) {
    values[i] = vsi.readDouble();
  }

  updateSpatialMetadata(pyramid, field.tag, values);
  updateCalibrationMetadata(field, tagPrefix, values);
  return formatArray(values);
}

private void updateSpatialMetadata(
  Pyramid pyramid, int tag, double[] values)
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

private void updateCalibrationMetadata(
  TagField field, String tagPrefix, double[] values)
{
  if (field.tag != VALUE ||
      !"Calibration Function ".equals(tagPrefix) ||
      field.realType != DOUBLE_2 ||
      values.length < 4 ||
      (values.length & 1) != 0)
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

private String formatArray(int[] values) {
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

private String formatArray(double[] values) {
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
    if (tag == STACK_TYPE) {
      getStackType(value);
      return;
    }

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
    else if (tag == EXPOSURE_TIME) {
      updateExposureTime(pyramid, value, tagPrefix);
    }
    else if (tag == CREATION_TIME && pyramid.acquisitionTime == null) {
      pyramid.acquisitionTime = Long.parseLong(value);
    }
    else if (tag == REFRACTIVE_INDEX) {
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
    else if (tag == BIT_DEPTH) {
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
    else if (tag == VALUE) {
      updatePrefixedValue(pyramid, value, tagPrefix);
    }
  }
  catch (NumberFormatException e) {
    LOGGER.debug("Could not parse tag " + tag, e);
  }
}

private void updateExposureTime(
  Pyramid pyramid, String value, String tagPrefix)
{
  long exposureTime = Long.parseLong(value);
  if (tagPrefix.isEmpty()) {
    pyramid.exposureTimes.add(exposureTime);
  }
  else {
    pyramid.defaultExposureTime = exposureTime;
    pyramid.otherExposureTimes.add(exposureTime);
  }
}

private void updatePrefixedValue(
  Pyramid pyramid, String value, String tagPrefix)
{
  double numericValue = DataTools.parseDouble(value);

  if ("Channel Wavelength ".equals(tagPrefix)) {
    pyramid.channelWavelengths.add(numericValue);
  }
  else if (tagPrefix.startsWith("Objective Working Distance")) {
    pyramid.workingDistance = numericValue;
  }
  else if ("Z start position".equals(tagPrefix)) {
    pyramid.zStart = numericValue;
  }
  else if ("Z increment".equals(tagPrefix)) {
    pyramid.zIncrement = numericValue;
  }
  else if ("Z value".equals(tagPrefix)) {
    pyramid.zValues.add(numericValue);
  }
  else if ("Timestamp ".equals(tagPrefix)) {
    pyramid.tValues.add(numericValue);
  }
}

private String normalizeValue(int tag, String value) {
  if (tag == STACK_TYPE) {
    return getStackType(value);
  }
  if (tag == DEVICE_SUBTYPE) {
    return getDeviceSubtype(value);
  }
  if (tag == DOCUMENT_TIME || tag == CREATION_TIME) {
    return DateTools.convertDate(
      Long.parseLong(value) * 1000, DateTools.UNIX);
  }
  return value;
}

private void updateReaderState(int tag, String value) {
  if (tag == HAS_EXTERNAL_FILE) {
    expectETS = Integer.parseInt(value) == 1;
  }
}

private void storeMetadata(
  int tag,
  String tagName,
  String value,
  boolean populateMetadata,
  String tagPrefix)
{
  if (tagName == null || !populateMetadata) {
    return;
  }

  String key = tagPrefix + tagName;
  if (metadataIndex >= 0) {
    addMetaList(
      key, value, pyramids.get(metadataIndex).originalMetadata);
  }
  else if (tag != VALUE || !tagPrefix.isEmpty()) {
    addGlobalMetaList(key, value);
  }

  if ("Channel Wavelength Value".equals(key)) {
    channelCount++;
  }
  else if ("Z valueValue".equals(key)) {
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

private void addDimensionIfAbsent(Pyramid pyramid, String axis) {
  if (!pyramid.dimensionOrdering.containsValue(dimensionTag)) {
    pyramid.dimensionOrdering.put(axis, dimensionTag);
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

private boolean moveToNextField(
  RandomAccessInputStream vsi, long containerStart, TagField field)
  throws Exception
{
  if (field.nextField == 0 || field.tag == -494804095) {
    long position = safeAdd(containerStart, field.dataSize + 32L);
    if (position >= 0 && position < vsi.length()) {
      vsi.seek(position);
    }
    return true;
  }

  long position = safeAdd(containerStart, field.nextField);
  if (position < 0 || position >= vsi.length()) {
    return true;
  }

  vsi.seek(position);
  return false;
}

private boolean hasBytes(
  RandomAccessInputStream vsi, long position, long byteCount)
  throws Exception
{
  return position >= 0 &&
    byteCount >= 0 &&
    position <= vsi.length() - byteCount;
}

private long safeAdd(long left, long right) {
  if (right > 0 && left > Long.MAX_VALUE - right) {
    return -1;
  }
  if (right < 0 && left < Long.MIN_VALUE - right) {
    return -1;
  }
  return left + right;
}

private static final class TagField {
  private final int tag;
  private final long nextField;
  private final int dataSize;
  private final int realType;
  private final boolean extraTag;
  private final boolean extendedField;
  private final boolean inlineData;
  private int secondTag = -1;

  private TagField(
    int fieldType, int tag, long nextField, int dataSize)
  {
    this.tag = tag;
    this.nextField = nextField;
    this.dataSize = dataSize;
    this.realType = fieldType & 0x00ffffff;
    this.extraTag = (fieldType & 0x08000000) != 0;
    this.extendedField = (fieldType & 0x10000000) != 0;
    this.inlineData = (fieldType & 0x40000000) != 0;
  }
}