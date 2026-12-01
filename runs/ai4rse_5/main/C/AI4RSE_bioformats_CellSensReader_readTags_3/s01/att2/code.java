private static final class VsiTagField {
  final int type;
  final int tag;
  final long nextOffset;
  final int size;
  final int realType;
  final int secondaryTag;
  final boolean extra;
  final boolean extended;
  final boolean inline;

  VsiTagField(
    int type, int tag, long nextOffset, int size, int secondaryTag)
  {
    this.type = type;
    this.tag = tag;
    this.nextOffset = nextOffset;
    this.size = size;
    this.realType = type & 0x00ffffff;
    this.secondaryTag = secondaryTag;
    this.extra = (type & 0x08000000) != 0;
    this.extended = (type & 0x10000000) != 0;
    this.inline = (type & 0x40000000) != 0;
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
  long containerOffset = vsi.getFilePointer();
  if (containerOffset + 24 >= vsi.length()) {
    return;
  }

  int tagCount = readTagContainerHeader(vsi, containerOffset);
  if (tagCount < 0 || tagCount > vsi.length()) {
    return;
  }

  LOGGER.debug("parsing {} tags from {}", tagCount, vsi.getFilePointer());

  for (int index = 0; index < tagCount; index++) {
    if (vsi.getFilePointer() + 16 >= vsi.length()) {
      break;
    }

    VsiTagField field = readTagField(vsi, index);
    if (field.tag < 0) {
      skipNegativeTagData(vsi, field);
      return;
    }

    prepareMetadataTarget(field.tag);
    String storedValue = processTagField(
      vsi, field, populateMetadata, tagPrefix);

    if (inDimensionProperties) {
      updateDimensionOrdering(field.tag, storedValue);
    }

    if (!seekToNextTag(vsi, containerOffset, field)) {
      return;
    }
  }
}

private int readTagContainerHeader(
  RandomAccessInputStream vsi, long containerOffset) throws IOException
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

  long dataOffset = containerOffset + dataFieldOffset;
  if (dataOffset < 0 || dataOffset >= vsi.length()) {
    return -1;
  }

  vsi.seek(dataOffset);
  return flags & 0x0fffffff;
}

private VsiTagField readTagField(
  RandomAccessInputStream vsi, int index) throws IOException
{
  int type = vsi.readInt();
  int tag = vsi.readInt();
  long nextOffset = vsi.readInt() & 0xffffffffL;
  int size = vsi.readInt();
  int secondaryTag =
    (type & 0x08000000) == 0 ? -1 : vsi.readInt();

  VsiTagField field =
    new VsiTagField(type, tag, nextOffset, size, secondaryTag);

  LOGGER.debug(
    "  tag #{}: fieldType={}, tag={}, nextField={}, dataSize={}",
    new Object[] {index, type, tag, nextOffset, size});
  LOGGER.debug("  inlineData = {}", field.inline);
  LOGGER.debug("  extraTag = {}", field.extra);
  LOGGER.debug("  extendedField = {}", field.extended);
  LOGGER.debug("  realType = {}", field.realType);

  return field;
}

private void skipNegativeTagData(
  RandomAccessInputStream vsi, VsiTagField field) throws IOException
{
  if (!field.inline &&
    field.size + vsi.getFilePointer() < vsi.length())
  {
    vsi.skipBytes(field.size);
  }
}

private void prepareMetadataTarget(int tag) {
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
  RandomAccessInputStream vsi, VsiTagField field,
  boolean populateMetadata, String tagPrefix)
  throws IOException, FormatException
{
  if (field.extended && field.realType == NEW_VOLUME_HEADER) {
    readNestedVolume(vsi, field, populateMetadata);
    return null;
  }

  if (field.extended &&
    (field.realType == PROPERTY_SET_VOLUME ||
      field.realType == NEW_MDIM_VOLUME_HEADER))
  {
    readPropertyVolume(vsi, field, tagPrefix);
    return null;
  }

  return readAndStoreTagValue(
    vsi, field, populateMetadata, tagPrefix);
}

private void readNestedVolume(
  RandomAccessInputStream vsi, VsiTagField field,
  boolean populateMetadata) throws IOException
{
  boolean dimensionVolume =
    field.tag == DIMENSION_DESCRIPTION_VOLUME;

  if (dimensionVolume) {
    dimensionTag = field.secondaryTag;
    inDimensionProperties = true;
  }

  try {
    long endOffset = vsi.getFilePointer() + field.size;
    while (vsi.getFilePointer() < endOffset &&
      vsi.getFilePointer() < vsi.length())
    {
      long startOffset = vsi.getFilePointer();
      readTags(
        vsi,
        populateMetadata || inDimensionProperties,
        getVolumeName(field.tag));

      if (vsi.getFilePointer() <= startOffset) {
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
  RandomAccessInputStream vsi, VsiTagField field, String tagPrefix)
{
  String nestedPrefix = tagPrefix;

  if (field.realType == NEW_MDIM_VOLUME_HEADER) {
    nestedPrefix = getVolumeName(field.tag);
    if (nestedPrefix.isEmpty()) {
      nestedPrefix = getPositionVolumeName(field.tag);
    }
  }

  readTags(vsi, field.tag != 2037, nestedPrefix);
}

private String getPositionVolumeName(int tag) {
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
  RandomAccessInputStream vsi, VsiTagField field,
  boolean populateMetadata, String tagPrefix) throws IOException
{
  String tagName = getTagName(field.tag);
  String value = field.inline ? String.valueOf(field.size) : " ";
  Pyramid pyramid = getCurrentPyramid();

  if (!field.inline && field.size > 0) {
    value = readTypedTagValue(vsi, field, tagPrefix, pyramid);
  }

  value = transformNamedValue(field.tag, value);

  if (pyramid != null) {
    updatePyramidFromTag(pyramid, field.tag, value, tagPrefix);
  }

  value = updateGeneralState(field.tag, value);
  storeTagMetadata(
    field.tag, tagName, value, tagPrefix, populateMetadata);

  return value;
}

private Pyramid getCurrentPyramid() {
  return metadataIndex < 0 ? null : pyramids.get(metadataIndex);
}

private String readTypedTagValue(
  RandomAccessInputStream vsi, VsiTagField field,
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
      return Boolean.valueOf(vsi.readBoolean()).toString();

    case TCHAR:
    case UNICODE_TCHAR:
      return readTextTagValue(vsi, field, pyramid);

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
      return readIntegerArrayTagValue(vsi, field, pyramid);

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
      return readDoubleArrayTagValue(
        vsi, field, tagPrefix, pyramid);

    case RGB:
      return readColorTagValue(vsi, false);

    case BGR:
      return readColorTagValue(vsi, true);

    default:
      return " ";
  }
}

private String readTextTagValue(
  RandomAccessInputStream vsi, VsiTagField field, Pyramid pyramid)
  throws IOException
{
  String value =
    DataTools.stripString(vsi.readString(field.size));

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

private String readIntegerArrayTagValue(
  RandomAccessInputStream vsi, VsiTagField field, Pyramid pyramid)
  throws IOException
{
  int[] values = new int[field.size / 4];
  for (int index = 0; index < values.length; index++) {
    values[index] = vsi.readInt();
  }

  if (pyramid != null) {
    updatePyramidFromIntegerArray(pyramid, field.tag, values);
  }

  return formatIntegerValues(values);
}

private void updatePyramidFromIntegerArray(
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

private String readDoubleArrayTagValue(
  RandomAccessInputStream vsi, VsiTagField field,
  String tagPrefix, Pyramid pyramid) throws IOException
{
  double[] values = new double[field.size / 8];
  for (int index = 0; index < values.length; index++) {
    values[index] = vsi.readDouble();
  }

  if (pyramid != null) {
    updatePyramidFromDoubleArray(pyramid, field.tag, values);
  }

  if (isCalibrationFunction(field, tagPrefix, values)) {
    storeCalibrationFunction(values);
  }

  return formatDoubleValues(values);
}

private void updatePyramidFromDoubleArray(
  Pyramid pyramid, int tag, double[] values)
{
  if (values.length < 2) {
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

private boolean isCalibrationFunction(
  VsiTagField field, String tagPrefix, double[] values)
{
  return field.tag == VALUE &&
    "Calibration Function ".equals(tagPrefix) &&
    field.realType == DOUBLE_2 &&
    values.length >= 4 &&
    values.length % 2 == 0;
}

private void storeCalibrationFunction(double[] values) {
  int pairCount = values.length / 2;
  double firstRaw = values[0];
  double firstCalibrated = values[1];
  double lastRaw = values[2 * (pairCount - 1)];
  double lastCalibrated = values[2 * (pairCount - 1) + 1];
  double rawRange = lastRaw - firstRaw;

  if (Math.abs(rawRange) <= Constants.EPSILON) {
    return;
  }

  double slope =
    (lastCalibrated - firstCalibrated) / rawRange;

  addGlobalMeta("Calibration Function Slope", slope);
  addGlobalMeta(
    "Calibration Function Origin", firstCalibrated);
  addGlobalMeta(
    "Calibration Function Final", lastCalibrated);
  addGlobalMeta(
    "Calibration Function NPoints", pairCount);
}

private String readColorTagValue(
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

private String formatIntegerValues(int[] values) {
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

private String transformNamedValue(int tag, String value) {
  if (tag == STACK_TYPE) {
    return getStackType(value);
  }
  if (tag == DEVICE_SUBTYPE) {
    return getDeviceSubtype(value);
  }
  return value;
}

private void updatePyramidFromTag(
  Pyramid pyramid, int tag, String value, String tagPrefix)
{
  try {
    if (updateDeviceTags(pyramid, tag, value)) {
      return;
    }
    if (updateAcquisitionTags(
      pyramid, tag, value, tagPrefix))
    {
      return;
    }
    if (updateObjectiveTags(pyramid, tag, value)) {
      return;
    }
    if (updateCameraTags(pyramid, tag, value)) {
      return;
    }
    updateDimensionValueTags(
      pyramid, tag, value, tagPrefix);
  }
  catch (NumberFormatException e) {
    LOGGER.debug("Could not parse tag " + tag, e);
  }
}

private boolean updateDeviceTags(
  Pyramid pyramid, int tag, String value)
{
  if (tag == DEVICE_SUBTYPE) {
    pyramid.deviceTypes.add(value);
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

private boolean updateAcquisitionTags(
  Pyramid pyramid, int tag, String value, String tagPrefix)
{
  if (tag == EXPOSURE_TIME && tagPrefix.length() == 0) {
    pyramid.exposureTimes.add(Long.parseLong(value));
  }
  else if (tag == EXPOSURE_TIME) {
    pyramid.defaultExposureTime = Long.parseLong(value);
    pyramid.otherExposureTimes.add(
      pyramid.defaultExposureTime);
  }
  else if (tag == CREATION_TIME &&
    pyramid.acquisitionTime == null)
  {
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

private boolean updateObjectiveTags(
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

private boolean updateCameraTags(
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

private void updateDimensionValueTags(
  Pyramid pyramid, int tag, String value, String tagPrefix)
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

private String updateGeneralState(int tag, String value) {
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
  int tag, String tagName, String value,
  String tagPrefix, boolean populateMetadata)
{
  if (tagName == null || !populateMetadata) {
    return;
  }

  String fullName = tagPrefix + tagName;

  if (metadataIndex >= 0) {
    addMetaList(
      fullName,
      value,
      pyramids.get(metadataIndex).originalMetadata);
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
  Pyramid pyramid = pyramids.get(metadataIndex);

  if (tag == Z_START) {
    addDimensionIfMissing(pyramid, "Z");
  }
  else if (tag == TIME_START || tag == DIMENSION_VALUE_ID) {
    addDimensionIfMissing(pyramid, "T");
  }
  else if (tag == LAMBDA_START) {
    addDimensionIfMissing(pyramid, "L");
  }
  else if (tag == CHANNEL_PROPERTIES) {
    updateChannelDimension(pyramid);
  }
  else if (tag == DIMENSION_MEANING &&
    storedValue != null)
  {
    updateDimensionMeaning(pyramid, storedValue);
  }
}

private void addDimensionIfMissing(
  Pyramid pyramid, String dimension)
{
  if (!pyramid.dimensionOrdering.containsValue(dimensionTag)) {
    pyramid.dimensionOrdering.put(dimension, dimensionTag);
  }
}

private void updateChannelDimension(Pyramid pyramid) {
  if (foundChannelTag) {
    addDimensionIfMissing(pyramid, "C");
  }
  else {
    foundChannelTag = true;
  }
}

private void updateDimensionMeaning(
  Pyramid pyramid, String storedValue) throws FormatException
{
  int dimension = -1;

  try {
    dimension = Integer.parseInt(storedValue);
  }
  catch (NumberFormatException e) {
    // Invalid values are handled below.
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

private boolean seekToNextTag(
  RandomAccessInputStream vsi, long containerOffset,
  VsiTagField field) throws IOException
{
  if (field.nextOffset == 0 || field.tag == -494804095) {
    long endOffset = containerOffset + field.size + 32;
    if (endOffset >= 0 && endOffset < vsi.length()) {
      vsi.seek(endOffset);
    }
    return false;
  }

  long nextOffset = containerOffset + field.nextOffset;
  if (nextOffset < 0 || nextOffset >= vsi.length()) {
    return false;
  }

  vsi.seek(nextOffset);
  return true;
}