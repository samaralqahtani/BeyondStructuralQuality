private static final class TagContainerHeader {
  private final long start;
  private final int tagCount;

  private TagContainerHeader(long start, int tagCount) {
    this.start = start;
    this.tagCount = tagCount;
  }
}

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

  private TagField(
    int fieldType, int tag, long nextField, int dataSize, int secondTag)
  {
    this.fieldType = fieldType;
    this.tag = tag;
    this.nextField = nextField;
    this.dataSize = dataSize;
    this.realType = fieldType & 0x00ffffff;
    this.secondTag = secondTag;
    this.extraTag = (fieldType & 0x08000000) != 0;
    this.extendedField = (fieldType & 0x10000000) != 0;
    this.inlineData = (fieldType & 0x40000000) != 0;
  }
}

private void readTags(
  RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix)
{
  try {
    TagContainerHeader header = readTagContainerHeader(vsi);
    if (header == null || header.tagCount > vsi.length()) {
      return;
    }

    LOGGER.debug(
      "parsing {} tags from {}", header.tagCount, vsi.getFilePointer());

    for (int index = 0; index < header.tagCount; index++) {
      if (!hasTagField(vsi)) {
        break;
      }

      TagField field = readTagField(vsi, index);
      if (field.tag < 0) {
        skipInvalidTagData(vsi, field);
        return;
      }

      updateMetadataIndex(field.tag);

      String storedValue = processTagField(
        vsi, field, populateMetadata, tagPrefix);

      updateDimensionOrdering(field.tag, storedValue);

      if (moveToNextField(vsi, header.start, field)) {
        return;
      }
    }
  }
  catch (Exception e) {
    LOGGER.debug("Failed to read all tags", e);
  }
}

private TagContainerHeader readTagContainerHeader(
  RandomAccessInputStream vsi) throws IOException
{
  long start = vsi.getFilePointer();
  if (start + 24 >= vsi.length()) {
    return null;
  }

  LOGGER.debug("reading tag container data from {}", start);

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

  long dataPosition = start + dataFieldOffset;
  if (dataPosition < 0) {
    return null;
  }

  vsi.seek(dataPosition);
  if (vsi.getFilePointer() >= vsi.length()) {
    return null;
  }

  return new TagContainerHeader(start, flags & 0x0fffffff);
}

private boolean hasTagField(RandomAccessInputStream vsi) throws IOException {
  return vsi.getFilePointer() + 16 < vsi.length();
}

private TagField readTagField(
  RandomAccessInputStream vsi, int index) throws IOException
{
  int fieldType = vsi.readInt();
  int tag = vsi.readInt();
  long nextField = vsi.readInt() & 0xffffffffL;
  int dataSize = vsi.readInt();
  boolean extraTag = (fieldType & 0x08000000) != 0;
  int secondTag = extraTag ? vsi.readInt() : -1;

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

  while (metadataIndex >= pyramids.size()) {
    pyramids.add(new Pyramid());
  }
}

private String processTagField(
  RandomAccessInputStream vsi,
  TagField field,
  boolean populateMetadata,
  String tagPrefix) throws IOException
{
  if (isNewVolume(field)) {
    readNewVolume(vsi, field, populateMetadata);
    return null;
  }

  if (isPropertyVolume(field)) {
    readPropertyVolume(vsi, field, tagPrefix);
    return null;
  }

  Pyramid pyramid =
    metadataIndex < 0 ? null : pyramids.get(metadataIndex);

  return readAndStoreTagValue(
    vsi, field, tagPrefix, populateMetadata, pyramid);
}

private boolean isNewVolume(TagField field) {
  return field.extendedField && field.realType == NEW_VOLUME_HEADER;
}

private boolean isPropertyVolume(TagField field) {
  return field.extendedField &&
    (field.realType == PROPERTY_SET_VOLUME ||
     field.realType == NEW_MDIM_VOLUME_HEADER);
}

private void readNewVolume(
  RandomAccessInputStream vsi,
  TagField field,
  boolean populateMetadata) throws IOException
{
  boolean dimensionVolume =
    field.tag == DIMENSION_DESCRIPTION_VOLUME;

  if (dimensionVolume) {
    dimensionTag = field.secondTag;
    inDimensionProperties = true;
  }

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

  if (dimensionVolume) {
    inDimensionProperties = false;
    foundChannelTag = false;
  }
}

private void readPropertyVolume(
  RandomAccessInputStream vsi, TagField field, String tagPrefix)
{
  String nestedPrefix = tagPrefix;

  if (field.realType == NEW_MDIM_VOLUME_HEADER) {
    nestedPrefix = getVolumeName(field.tag);
    if (nestedPrefix.isEmpty()) {
      nestedPrefix = getDimensionVolumeName(field.tag);
    }
  }

  readTags(vsi, field.tag != 2037, nestedPrefix);
}

private String getDimensionVolumeName(int tag) {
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

private String readAndStoreTagValue(
  RandomAccessInputStream vsi,
  TagField field,
  String tagPrefix,
  boolean populateMetadata,
  Pyramid pyramid) throws IOException
{
  String tagName = getTagName(field.tag);
  String value = field.inlineData
    ? String.valueOf(field.dataSize)
    : " ";

  if (!field.inlineData && field.dataSize > 0) {
    value = readTagValue(vsi, field, tagPrefix, pyramid);
  }

  if (pyramid != null) {
    value = updatePyramidMetadata(
      pyramid, field.tag, tagPrefix, value);
  }

  value = normalizeGeneralValue(field.tag, value);
  storeTagMetadata(
    field.tag,
    tagName,
    tagPrefix,
    value,
    populateMetadata,
    pyramid);

  return value;
}

private String readTagValue(
  RandomAccessInputStream vsi,
  TagField field,
  String tagPrefix,
  Pyramid pyramid) throws IOException
{
  int type = field.realType;

  if (type == CHAR || type == UCHAR) {
    return String.valueOf(vsi.read());
  }
  if (type == SHORT || type == USHORT) {
    return String.valueOf(vsi.readShort());
  }
  if (isIntegerType(type)) {
    return String.valueOf(vsi.readInt());
  }
  if (isLongType(type)) {
    return String.valueOf(vsi.readLong());
  }
  if (type == FLOAT) {
    return String.valueOf(vsi.readFloat());
  }
  if (type == DOUBLE || type == DATE) {
    return String.valueOf(vsi.readDouble());
  }
  if (type == BOOLEAN) {
    return Boolean.toString(vsi.readBoolean());
  }
  if (type == TCHAR || type == UNICODE_TCHAR) {
    return readStringValue(vsi, field, pyramid);
  }
  if (isIntegerArrayType(type)) {
    return readIntegerArray(vsi, field, pyramid);
  }
  if (isDoubleArrayType(type)) {
    return readDoubleArray(vsi, field, tagPrefix, pyramid);
  }
  if (type == RGB) {
    return readColor(vsi, false);
  }
  if (type == BGR) {
    return readColor(vsi, true);
  }

  return " ";
}

private boolean isIntegerType(int type) {
  return type == INT ||
    type == UINT ||
    type == DWORD ||
    type == FIELD_TYPE ||
    type == MEM_MODEL ||
    type == COLOR_SPACE;
}

private boolean isLongType(int type) {
  return type == LONG ||
    type == ULONG ||
    type == TIMESTAMP;
}

private boolean isIntegerArrayType(int type) {
  return type == INT_2 ||
    type == INT_INTERVAL ||
    type == INT_ARRAY_2 ||
    type == INT_3 ||
    type == INT_ARRAY_3 ||
    type == INT_4 ||
    type == INT_RECT ||
    type == INT_ARRAY_4 ||
    type == INT_ARRAY_5 ||
    type == DIM_INDEX_1 ||
    type == DIM_INDEX_2 ||
    type == VOLUME_INDEX ||
    type == PIXEL_INFO_TYPE;
}

private boolean isDoubleArrayType(int type) {
  return type == COMPLEX ||
    type == DOUBLE_2 ||
    type == DOUBLE_INTERVAL ||
    type == DOUBLE_ARRAY_2 ||
    type == DOUBLE_3 ||
    type == DOUBLE_ARRAY_3 ||
    type == DOUBLE_4 ||
    type == DOUBLE_RECT ||
    type == DOUBLE_2_2 ||
    type == DOUBLE_3_3 ||
    type == DOUBLE_4_4;
}

private String readStringValue(
  RandomAccessInputStream vsi,
  TagField field,
  Pyramid pyramid) throws IOException
{
  String value =
    DataTools.stripString(vsi.readString(field.dataSize));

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

private String readIntegerArray(
  RandomAccessInputStream vsi,
  TagField field,
  Pyramid pyramid) throws IOException
{
  int[] values = new int[field.dataSize / 4];
  for (int index = 0; index < values.length; index++) {
    values[index] = vsi.readInt();
  }

  updateIntegerArrayMetadata(field.tag, values, pyramid);
  return formatIntValues(values);
}

private void updateIntegerArrayMetadata(
  int tag, int[] values, Pyramid pyramid)
{
  if (pyramid == null) {
    return;
  }

  if (tag == IMAGE_BOUNDARY && pyramid.width == null) {
    pyramid.width = values[2];
    pyramid.height = values[3];
  }
  else if (tag == TILE_ORIGIN) {
    pyramid.tileOriginX = values[0];
    pyramid.tileOriginY = values[1];
  }
}

private String readDoubleArray(
  RandomAccessInputStream vsi,
  TagField field,
  String tagPrefix,
  Pyramid pyramid) throws IOException
{
  double[] values = new double[field.dataSize / 8];
  for (int index = 0; index < values.length; index++) {
    values[index] = vsi.readDouble();
  }

  updateDoubleArrayMetadata(field.tag, values, pyramid);
  addCalibrationMetadata(field, tagPrefix, values);
  return formatDoubleValues(values);
}

private void updateDoubleArrayMetadata(
  int tag, double[] values, Pyramid pyramid)
{
  if (pyramid == null) {
    return;
  }

  if (tag == RWC_FRAME_SCALE &&
    pyramid.physicalSizeX == null)
  {
    pyramid.physicalSizeX = values[0];
    pyramid.physicalSizeY = values[1];
  }
  else if (tag == RWC_FRAME_ORIGIN &&
    pyramid.originX == null)
  {
    pyramid.originX = values[0];
    pyramid.originY = values[1];
  }
}

private void addCalibrationMetadata(
  TagField field, String tagPrefix, double[] values)
{
  if (field.tag != VALUE ||
    !"Calibration Function ".equals(tagPrefix) ||
    field.realType != DOUBLE_2 ||
    values.length < 4 ||
    values.length % 2 != 0)
  {
    return;
  }

  int pointCount = values.length / 2;
  double rawFirst = values[0];
  double calibratedFirst = values[1];
  double rawLast = values[2 * (pointCount - 1)];
  double calibratedLast = values[2 * (pointCount - 1) + 1];
  double rawRange = rawLast - rawFirst;

  if (Math.abs(rawRange) <= Constants.EPSILON) {
    return;
  }

  double slope =
    (calibratedLast - calibratedFirst) / rawRange;

  addGlobalMeta("Calibration Function Slope", slope);
  addGlobalMeta(
    "Calibration Function Origin", calibratedFirst);
  addGlobalMeta(
    "Calibration Function Final", calibratedLast);
  addGlobalMeta(
    "Calibration Function NPoints", pointCount);
}

private String readColor(
  RandomAccessInputStream vsi, boolean bgr) throws IOException
{
  int first = vsi.read();
  int green = vsi.read();
  int third = vsi.read();

  int red = bgr ? third : first;
  int blue = bgr ? first : third;

  return "red = " + red +
    ", green = " + green +
    ", blue = " + blue;
}

private String formatIntValues(int[] values) {
  StringBuilder result = new StringBuilder();

  if (values.length > 1) {
    result.append('(');
  }

  for (int index = 0; index < values.length; index++) {
    if (index > 0) {
      result.append(", ");
    }
    result.append(values[index]);
  }

  if (values.length > 1) {
    result.append(')');
  }

  return result.toString();
}

private String formatDoubleValues(double[] values) {
  StringBuilder result = new StringBuilder();

  if (values.length > 1) {
    result.append('(');
  }

  for (int index = 0; index < values.length; index++) {
    if (index > 0) {
      result.append(", ");
    }
    result.append(values[index]);
  }

  if (values.length > 1) {
    result.append(')');
  }

  return result.toString();
}

private String updatePyramidMetadata(
  Pyramid pyramid, int tag, String tagPrefix, String value)
{
  try {
    if (tag == STACK_TYPE) {
      return getStackType(value);
    }

    if (updateDeviceMetadata(pyramid, tag, value)) {
      return tag == DEVICE_SUBTYPE
        ? getDeviceSubtype(value)
        : value;
    }

    if (updateAcquisitionMetadata(
      pyramid, tag, tagPrefix, value))
    {
      return value;
    }

    if (updateObjectiveMetadata(pyramid, tag, value)) {
      return value;
    }

    if (updateCameraMetadata(pyramid, tag, value)) {
      return value;
    }

    updateDimensionValueMetadata(
      pyramid, tag, tagPrefix, value);
  }
  catch (NumberFormatException e) {
    LOGGER.debug("Could not parse tag " + tag, e);
  }

  return value;
}

private boolean updateDeviceMetadata(
  Pyramid pyramid, int tag, String value)
{
  if (tag == DEVICE_SUBTYPE) {
    pyramid.deviceTypes.add(getDeviceSubtype(value));
    return true;
  }
  if (tag == DEVICE_ID) {
    pyramid.deviceIDs.add(value);
    return true;
  }
  if (tag == DEVICE_NAME) {
    pyramid.deviceNames.add(value);
    return true;
  }
  if (tag == DEVICE_MANUFACTURER) {
    pyramid.deviceManufacturers.add(value);
    return true;
  }

  return false;
}

private boolean updateAcquisitionMetadata(
  Pyramid pyramid, int tag, String tagPrefix, String value)
{
  if (tag == EXPOSURE_TIME && tagPrefix.length() == 0) {
    pyramid.exposureTimes.add(Long.parseLong(value));
    return true;
  }

  if (tag == EXPOSURE_TIME) {
    pyramid.defaultExposureTime = Long.parseLong(value);
    pyramid.otherExposureTimes.add(
      pyramid.defaultExposureTime);
    return true;
  }

  if (tag == CREATION_TIME &&
    pyramid.acquisitionTime == null)
  {
    pyramid.acquisitionTime = Long.parseLong(value);
    return true;
  }

  return false;
}

private boolean updateObjectiveMetadata(
  Pyramid pyramid, int tag, String value)
{
  if (tag == REFRACTIVE_INDEX) {
    pyramid.refractiveIndex = DataTools.parseDouble(value);
    return true;
  }
  if (tag == OBJECTIVE_MAG) {
    pyramid.magnification = DataTools.parseDouble(value);
    return true;
  }
  if (tag == NUMERICAL_APERTURE) {
    pyramid.numericalAperture = DataTools.parseDouble(value);
    return true;
  }
  if (tag == WORKING_DISTANCE) {
    pyramid.workingDistance = DataTools.parseDouble(value);
    return true;
  }
  if (tag == OBJECTIVE_NAME) {
    pyramid.objectiveNames.add(value);
    return true;
  }
  if (tag == OBJECTIVE_TYPE) {
    pyramid.objectiveTypes.add(Integer.parseInt(value));
    return true;
  }

  return false;
}

private boolean updateCameraMetadata(
  Pyramid pyramid, int tag, String value)
{
  if (tag == BIT_DEPTH) {
    pyramid.bitDepth = Integer.parseInt(value);
    return true;
  }
  if (tag == X_BINNING) {
    pyramid.binningX = Integer.parseInt(value);
    return true;
  }
  if (tag == Y_BINNING) {
    pyramid.binningY = Integer.parseInt(value);
    return true;
  }
  if (tag == DEFAULT_BACKGROUND_COLOR) {
    pyramid.fillColor = Byte.parseByte(value);
    return true;
  }

  if (!isCameraDoubleTag(tag)) {
    return false;
  }

  Double parsed = DataTools.parseDouble(value);

  if (tag == CAMERA_GAIN) {
    pyramid.gain = parsed;
  }
  else if (tag == CAMERA_OFFSET) {
    pyramid.offset = parsed;
  }
  else if (tag == RED_GAIN) {
    pyramid.redGain = parsed;
  }
  else if (tag == GREEN_GAIN) {
    pyramid.greenGain = parsed;
  }
  else if (tag == BLUE_GAIN) {
    pyramid.blueGain = parsed;
  }
  else if (tag == RED_OFFSET) {
    pyramid.redOffset = parsed;
  }
  else if (tag == GREEN_OFFSET) {
    pyramid.greenOffset = parsed;
  }
  else if (tag == BLUE_OFFSET) {
    pyramid.blueOffset = parsed;
  }

  return true;
}

private boolean isCameraDoubleTag(int tag) {
  return tag == CAMERA_GAIN ||
    tag == CAMERA_OFFSET ||
    tag == RED_GAIN ||
    tag == GREEN_GAIN ||
    tag == BLUE_GAIN ||
    tag == RED_OFFSET ||
    tag == GREEN_OFFSET ||
    tag == BLUE_OFFSET;
}

private void updateDimensionValueMetadata(
  Pyramid pyramid, int tag, String tagPrefix, String value)
{
  if (tag != VALUE) {
    return;
  }

  if ("Channel Wavelength ".equals(tagPrefix)) {
    pyramid.channelWavelengths.add(
      DataTools.parseDouble(value));
  }
  else if (tagPrefix.startsWith(
    "Objective Working Distance"))
  {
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

private String normalizeGeneralValue(int tag, String value) {
  if (tag == DOCUMENT_TIME || tag == CREATION_TIME) {
    value = DateTools.convertDate(
      Long.parseLong(value) * 1000,
      DateTools.UNIX);
  }

  if (tag == HAS_EXTERNAL_FILE) {
    expectETS = Integer.parseInt(value) == 1;
  }

  return value;
}

private void storeTagMetadata(
  int tag,
  String tagName,
  String tagPrefix,
  String value,
  boolean populateMetadata,
  Pyramid pyramid)
{
  if (tagName == null || !populateMetadata) {
    return;
  }

  String fullName = tagPrefix + tagName;

  if (pyramid != null) {
    addMetaList(
      fullName, value, pyramid.originalMetadata);
  }
  else if (tag != VALUE || tagPrefix.length() > 0) {
    addGlobalMetaList(fullName, value);
  }

  if ("Channel Wavelength Value".equals(fullName)) {
    channelCount++;
  }
  else if ("Z valueValue".equals(fullName)) {
    zCount++;
  }
}

private void updateDimensionOrdering(
  int tag, String storedValue) throws FormatException
{
  if (!inDimensionProperties) {
    return;
  }

  Pyramid pyramid = pyramids.get(metadataIndex);

  if (tag == Z_START && !hasCurrentDimension(pyramid)) {
    pyramid.dimensionOrdering.put("Z", dimensionTag);
  }
  else if ((tag == TIME_START ||
    tag == DIMENSION_VALUE_ID) &&
    !hasCurrentDimension(pyramid))
  {
    pyramid.dimensionOrdering.put("T", dimensionTag);
  }
  else if (tag == LAMBDA_START &&
    !hasCurrentDimension(pyramid))
  {
    pyramid.dimensionOrdering.put("L", dimensionTag);
  }
  else if (tag == CHANNEL_PROPERTIES &&
    foundChannelTag &&
    !hasCurrentDimension(pyramid))
  {
    pyramid.dimensionOrdering.put("C", dimensionTag);
  }
  else if (tag == CHANNEL_PROPERTIES) {
    foundChannelTag = true;
  }
  else if (tag == DIMENSION_MEANING &&
    storedValue != null)
  {
    setExplicitDimensionOrdering(pyramid, storedValue);
  }
}

private boolean hasCurrentDimension(Pyramid pyramid) {
  return pyramid.dimensionOrdering.containsValue(dimensionTag);
}

private void setExplicitDimensionOrdering(
  Pyramid pyramid, String storedValue) throws FormatException
{
  int dimension = -1;

  try {
    dimension = Integer.parseInt(storedValue);
  }
  catch (NumberFormatException e) {
    // Preserve the invalid sentinel for the error below.
  }

  if (dimension == Z) {
    pyramid.dimensionOrdering.put("Z", dimensionTag);
    return;
  }
  if (dimension == T) {
    pyramid.dimensionOrdering.put("T", dimensionTag);
    return;
  }
  if (dimension == LAMBDA) {
    pyramid.dimensionOrdering.put("L", dimensionTag);
    return;
  }
  if (dimension == C) {
    pyramid.dimensionOrdering.put("C", dimensionTag);
    return;
  }
  if (dimension == PHASE) {
    pyramid.dimensionOrdering.put("P", dimensionTag);
  }

  throw new FormatException("Invalid dimension: " + dimension);
}

private boolean moveToNextField(
  RandomAccessInputStream vsi,
  long containerStart,
  TagField field) throws IOException
{
  if (field.nextField == 0 || field.tag == -494804095) {
    long dataPosition = containerStart + field.dataSize;
    long fallbackPosition = dataPosition + 32;

    if (fallbackPosition < vsi.length() &&
      dataPosition >= 0)
    {
      vsi.seek(fallbackPosition);
    }

    return true;
  }

  long nextPosition = containerStart + field.nextField;
  if (nextPosition >= 0 && nextPosition < vsi.length()) {
    vsi.seek(nextPosition);
    return false;
  }

  return true;
}