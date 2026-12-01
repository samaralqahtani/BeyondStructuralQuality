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
    this.realType = fieldType & 0xffffff;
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
    long containerOffset = vsi.getFilePointer();
    if (!readTagContainerHeader(vsi, containerOffset)) {
      return;
    }

    int tagCount = currentTagCount;
    LOGGER.debug("parsing {} tags from {}", tagCount, vsi.getFilePointer());

    if (tagCount > vsi.length()) {
      return;
    }

    for (int index = 0; index < tagCount; index++) {
      if (vsi.getFilePointer() + 16 >= vsi.length()) {
        break;
      }

      TagField field = readTagField(vsi, index);
      if (field.tag < 0) {
        skipInvalidTagData(vsi, field);
        return;
      }

      updateMetadataIndex(field.tag);
      Pyramid pyramid = getCurrentPyramid();

      String storedValue;
      if (isNewVolume(field)) {
        readNewVolume(vsi, field, populateMetadata);
        storedValue = null;
      }
      else if (isPropertyVolume(field)) {
        readPropertyVolume(vsi, field, tagPrefix);
        storedValue = null;
      }
      else {
        storedValue = readAndStoreTagValue(
          vsi, field, pyramid, populateMetadata, tagPrefix);
      }

      updateDimensionOrdering(field.tag, storedValue);

      if (!moveToNextTag(vsi, containerOffset, field)) {
        return;
      }
    }
  }
  catch (Exception e) {
    LOGGER.debug("Failed to read all tags", e);
  }
}

private int currentTagCount;

private boolean readTagContainerHeader(
  RandomAccessInputStream vsi, long containerOffset) throws IOException
{
  if (containerOffset + 24 >= vsi.length()) {
    return false;
  }

  LOGGER.debug("reading tag container data from {}", containerOffset);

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

  currentTagCount = flags & 0x0fffffff;
  long dataOffset = containerOffset + dataFieldOffset;
  if (dataOffset < 0) {
    return false;
  }

  vsi.seek(dataOffset);
  return vsi.getFilePointer() < vsi.length();
}

private TagField readTagField(RandomAccessInputStream vsi, int index)
  throws IOException
{
  int fieldType = vsi.readInt();
  int tag = vsi.readInt();
  long nextField = vsi.readInt() & 0xffffffffL;
  int dataSize = vsi.readInt();
  boolean extraTag = (fieldType & 0x08000000) != 0;
  int secondTag = extraTag ? vsi.readInt() : -1;

  TagField field =
    new TagField(fieldType, tag, nextField, dataSize, secondTag);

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
  throws IOException
{
  if (!field.inlineData &&
    field.dataSize + vsi.getFilePointer() < vsi.length())
  {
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

private boolean isNewVolume(TagField field) {
  return field.extendedField && field.realType == NEW_VOLUME_HEADER;
}

private boolean isPropertyVolume(TagField field) {
  return field.extendedField &&
    (field.realType == PROPERTY_SET_VOLUME ||
      field.realType == NEW_MDIM_VOLUME_HEADER);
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
      nestedPrefix = getDimensionValuePrefix(field.tag);
    }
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

private String readAndStoreTagValue(
  RandomAccessInputStream vsi,
  TagField field,
  Pyramid pyramid,
  boolean populateMetadata,
  String tagPrefix) throws IOException
{
  String tagName = getTagName(field.tag);
  String value = field.inlineData ?
    String.valueOf(field.dataSize) : " ";

  if (!field.inlineData && field.dataSize > 0) {
    value = readTypedTagValue(vsi, field, pyramid, tagPrefix, value);
  }

  value = updatePyramidMetadata(field.tag, value, pyramid, tagPrefix);
  value = normalizeSpecialValue(field.tag, value);
  storeTagMetadata(
    field.tag, tagName, value, populateMetadata, tagPrefix);

  return value;
}

private String readTypedTagValue(
  RandomAccessInputStream vsi,
  TagField field,
  Pyramid pyramid,
  String tagPrefix,
  String defaultValue) throws IOException
{
  int type = field.realType;

  if (isType(type, CHAR, UCHAR)) {
    return String.valueOf(vsi.read());
  }
  if (isType(type, SHORT, USHORT)) {
    return String.valueOf(vsi.readShort());
  }
  if (isType(
    type, INT, UINT, DWORD, FIELD_TYPE, MEM_MODEL, COLOR_SPACE))
  {
    return String.valueOf(vsi.readInt());
  }
  if (isType(type, LONG, ULONG, TIMESTAMP)) {
    return String.valueOf(vsi.readLong());
  }
  if (type == FLOAT) {
    return String.valueOf(vsi.readFloat());
  }
  if (isType(type, DOUBLE, DATE)) {
    return String.valueOf(vsi.readDouble());
  }
  if (type == BOOLEAN) {
    return Boolean.toString(vsi.readBoolean());
  }
  if (isType(type, TCHAR, UNICODE_TCHAR)) {
    return readStringTag(vsi, field, pyramid);
  }
  if (isIntegerArrayType(type)) {
    return readIntegerArrayTag(vsi, field, pyramid);
  }
  if (isDoubleArrayType(type)) {
    return readDoubleArrayTag(vsi, field, pyramid, tagPrefix);
  }
  if (type == RGB) {
    return readColor(vsi, false);
  }
  if (type == BGR) {
    return readColor(vsi, true);
  }

  return defaultValue;
}

private boolean isType(int actual, int... expected) {
  for (int type : expected) {
    if (actual == type) {
      return true;
    }
  }
  return false;
}

private boolean isIntegerArrayType(int type) {
  return isType(
    type,
    INT_2,
    INT_INTERVAL,
    INT_ARRAY_2,
    INT_3,
    INT_ARRAY_3,
    INT_4,
    INT_RECT,
    INT_ARRAY_4,
    INT_ARRAY_5,
    DIM_INDEX_1,
    DIM_INDEX_2,
    VOLUME_INDEX,
    PIXEL_INFO_TYPE);
}

private boolean isDoubleArrayType(int type) {
  return isType(
    type,
    COMPLEX,
    DOUBLE_2,
    DOUBLE_INTERVAL,
    DOUBLE_ARRAY_2,
    DOUBLE_3,
    DOUBLE_ARRAY_3,
    DOUBLE_4,
    DOUBLE_RECT,
    DOUBLE_2_2,
    DOUBLE_3_3,
    DOUBLE_4_4);
}

private String readStringTag(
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

private String readIntegerArrayTag(
  RandomAccessInputStream vsi, TagField field, Pyramid pyramid)
  throws IOException
{
  int[] values = new int[field.dataSize / 4];
  for (int index = 0; index < values.length; index++) {
    values[index] = vsi.readInt();
  }

  updatePyramidFromIntegerArray(field.tag, values, pyramid);
  return formatValues(values);
}

private void updatePyramidFromIntegerArray(
  int tag, int[] values, Pyramid pyramid)
{
  if (pyramid == null) {
    return;
  }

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

private String readDoubleArrayTag(
  RandomAccessInputStream vsi,
  TagField field,
  Pyramid pyramid,
  String tagPrefix) throws IOException
{
  double[] values = new double[field.dataSize / 8];
  for (int index = 0; index < values.length; index++) {
    values[index] = vsi.readDouble();
  }

  updatePyramidFromDoubleArray(field.tag, values, pyramid);
  storeCalibrationMetadata(field, tagPrefix, values);
  return formatValues(values);
}

private void updatePyramidFromDoubleArray(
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

private void storeCalibrationMetadata(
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

private String formatValues(int[] values) {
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

private String formatValues(double[] values) {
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

private String updatePyramidMetadata(
  int tag, String value, Pyramid pyramid, String tagPrefix)
{
  if (pyramid == null) {
    return value;
  }

  try {
    return applyPyramidMetadata(tag, value, pyramid, tagPrefix);
  }
  catch (NumberFormatException e) {
    LOGGER.debug("Could not parse tag " + tag, e);
    return value;
  }
}

private String applyPyramidMetadata(
  int tag, String value, Pyramid pyramid, String tagPrefix)
{
  if (tag == STACK_TYPE) {
    return getStackType(value);
  }
  if (tag == DEVICE_SUBTYPE) {
    String subtype = getDeviceSubtype(value);
    pyramid.deviceTypes.add(subtype);
    return subtype;
  }
  if (tag == DEVICE_ID) {
    pyramid.deviceIDs.add(value);
  }
  else if (tag == DEVICE_NAME) {
    pyramid.deviceNames.add(value);
  }
  else if (tag == DEVICE_MANUFACTURER) {
    pyramid.deviceManufacturers.add(value);
  }
  else if (tag == EXPOSURE_TIME) {
    updateExposureTime(value, pyramid, tagPrefix);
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
    applyPrefixedValue(value, pyramid, tagPrefix);
  }

  return value;
}

private void updateExposureTime(
  String value, Pyramid pyramid, String tagPrefix)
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

private void applyPrefixedValue(
  String value, Pyramid pyramid, String tagPrefix)
{
  Double parsedValue = DataTools.parseDouble(value);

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

private String normalizeSpecialValue(int tag, String value) {
  if (tag == DOCUMENT_TIME || tag == CREATION_TIME) {
    return DateTools.convertDate(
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
      metadataName, value, pyramids.get(metadataIndex).originalMetadata);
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
  else if (tag == CHANNEL_PROPERTIES) {
    updateChannelDimension(pyramid);
  }
  else if (tag == DIMENSION_MEANING && storedValue != null) {
    updateDimensionFromMeaning(pyramid, storedValue);
  }
}

private void addDimensionIfAbsent(Pyramid pyramid, String dimension) {
  if (!pyramid.dimensionOrdering.containsValue(dimensionTag)) {
    pyramid.dimensionOrdering.put(dimension, dimensionTag);
  }
}

private void updateChannelDimension(Pyramid pyramid) {
  if (foundChannelTag) {
    addDimensionIfAbsent(pyramid, "C");
  }
  else {
    foundChannelTag = true;
  }
}

private void updateDimensionFromMeaning(
  Pyramid pyramid, String storedValue) throws FormatException
{
  int dimension;
  try {
    dimension = Integer.parseInt(storedValue);
  }
  catch (NumberFormatException e) {
    dimension = -1;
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

private boolean moveToNextTag(
  RandomAccessInputStream vsi, long containerOffset, TagField field)
  throws IOException
{
  if (field.nextField == 0 || field.tag == -494804095) {
    long trailingOffset = containerOffset + field.dataSize + 32;
    if (trailingOffset >= 0 && trailingOffset < vsi.length()) {
      vsi.seek(trailingOffset);
    }
    return false;
  }

  long nextOffset = containerOffset + field.nextField;
  if (nextOffset < 0 || nextOffset >= vsi.length()) {
    return false;
  }

  vsi.seek(nextOffset);
  return true;
}