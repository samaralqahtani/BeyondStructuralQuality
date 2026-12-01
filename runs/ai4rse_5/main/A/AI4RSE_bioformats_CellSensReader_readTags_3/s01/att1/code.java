private void readTags(
  RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix)
{
  try {
    parseTagContainer(vsi, populateMetadata, tagPrefix);
  }
  catch (Exception e) {
    LOGGER.debug("Failed to read all tags", e);
  }
}

private void parseTagContainer(
  RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix)
  throws Exception
{
  long containerStart = vsi.getFilePointer();
  if (!hasTagHeader(vsi, containerStart)) {
    return;
  }

  TagContainerHeader header = readTagContainerHeader(vsi);
  if (!seekToDataFields(vsi, containerStart, header.dataFieldOffset)) {
    return;
  }

  LOGGER.debug(
    "parsing {} tags from {}", header.tagCount, vsi.getFilePointer());

  if (header.tagCount > vsi.length()) {
    return;
  }

  for (int index = 0; index < header.tagCount; index++) {
    if (!hasDataField(vsi)) {
      break;
    }

    TagField field = readTagField(vsi, index);
    if (!prepareTag(vsi, field)) {
      return;
    }

    ensurePyramidExists();

    String storedValue = processTag(
      vsi, field, populateMetadata, tagPrefix);

    updateDimensionOrdering(field.tag, storedValue);

    if (isLastField(field)) {
      seekPastContainerIfPossible(vsi, containerStart, field.dataSize);
      return;
    }

    if (!seekToNextField(vsi, containerStart, field.nextField)) {
      break;
    }
  }
}

private boolean hasTagHeader(RandomAccessInputStream vsi, long position)
  throws Exception
{
  return position >= 0 &&
    position <= vsi.length() &&
    vsi.length() - position > 24;
}

private TagContainerHeader readTagContainerHeader(
  RandomAccessInputStream vsi) throws Exception
{
  LOGGER.debug("reading tag container data from {}", vsi.getFilePointer());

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

private boolean seekToDataFields(
  RandomAccessInputStream vsi, long containerStart, long offset)
  throws Exception
{
  Long position = safeAdd(containerStart, offset);
  if (position == null || position < 0 || position >= vsi.length()) {
    return false;
  }

  vsi.seek(position);
  return true;
}

private boolean hasDataField(RandomAccessInputStream vsi) throws Exception {
  long position = vsi.getFilePointer();
  return position >= 0 &&
    position <= vsi.length() &&
    vsi.length() - position > 16;
}

private TagField readTagField(RandomAccessInputStream vsi, int index)
  throws Exception
{
  int fieldType = vsi.readInt();
  int tag = vsi.readInt();
  long nextField = vsi.readInt() & 0xffffffffL;
  int dataSize = vsi.readInt();

  LOGGER.debug(
    "  tag #{}: fieldType={}, tag={}, nextField={}, dataSize={}",
    new Object[] {index, fieldType, tag, nextField, dataSize});

  TagField field = new TagField(fieldType, tag, nextField, dataSize);
  if (field.extraTag) {
    field.secondTag = vsi.readInt();
  }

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
    if (!field.inlineData &&
      field.dataSize >= 0 &&
      field.dataSize < vsi.length() - vsi.getFilePointer())
    {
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
  return true;
}

private void ensurePyramidExists() {
  while (metadataIndex >= pyramids.size()) {
    pyramids.add(new Pyramid());
  }
}

private String processTag(
  RandomAccessInputStream vsi,
  TagField field,
  boolean populateMetadata,
  String tagPrefix) throws Exception
{
  if (field.extendedField && field.realType == NEW_VOLUME_HEADER) {
    processVolumeHeader(vsi, field, populateMetadata);
    return null;
  }

  if (field.extendedField &&
    (field.realType == PROPERTY_SET_VOLUME ||
      field.realType == NEW_MDIM_VOLUME_HEADER))
  {
    processNestedPropertySet(vsi, field, tagPrefix);
    return null;
  }

  return processValueTag(vsi, field, populateMetadata, tagPrefix);
}

private void processVolumeHeader(
  RandomAccessInputStream vsi,
  TagField field,
  boolean populateMetadata) throws Exception
{
  boolean dimensionDescription = field.tag == DIMENSION_DESCRIPTION_VOLUME;
  if (dimensionDescription) {
    dimensionTag = field.secondTag;
    inDimensionProperties = true;
  }

  try {
    long startPointer = vsi.getFilePointer();
    Long requestedEnd = safeAdd(startPointer, field.dataSize);
    long endPointer = requestedEnd == null
      ? vsi.length()
      : Math.min(requestedEnd, vsi.length());

    while (vsi.getFilePointer() < endPointer) {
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
    if (dimensionDescription) {
      inDimensionProperties = false;
      foundChannelTag = false;
    }
  }
}

private void processNestedPropertySet(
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

private String processValueTag(
  RandomAccessInputStream vsi,
  TagField field,
  boolean populateMetadata,
  String tagPrefix) throws Exception
{
  String tagName = getTagName(field.tag);
  Pyramid pyramid = getCurrentPyramid();
  String value = readTagValue(vsi, field, pyramid, tagPrefix);

  if (pyramid != null) {
    applyPyramidMetadata(field.tag, value, tagPrefix, pyramid);
  }

  value = applyGeneralTagTransformations(field.tag, value);
  storeTagMetadata(
    field.tag, tagName, value, populateMetadata, tagPrefix);

  return value;
}

private Pyramid getCurrentPyramid() {
  return metadataIndex < 0 ? null : pyramids.get(metadataIndex);
}

private String readTagValue(
  RandomAccessInputStream vsi,
  TagField field,
  Pyramid pyramid,
  String tagPrefix) throws Exception
{
  if (field.inlineData) {
    return String.valueOf(field.dataSize);
  }
  if (field.dataSize <= 0) {
    return " ";
  }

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
      return readRgb(vsi, false);

    case BGR:
      return readRgb(vsi, true);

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

private String readIntegerValues(
  RandomAccessInputStream vsi, TagField field, Pyramid pyramid)
  throws Exception
{
  int[] values = new int[field.dataSize / 4];
  for (int index = 0; index < values.length; index++) {
    values[index] = vsi.readInt();
  }

  if (pyramid != null) {
    applyIntegerArrayMetadata(field.tag, values, pyramid);
  }

  return formatValues(values);
}

private void applyIntegerArrayMetadata(
  int tag, int[] values, Pyramid pyramid)
{
  if (tag == IMAGE_BOUNDARY &&
    values.length >= 4 &&
    pyramid.width == null)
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
  for (int index = 0; index < values.length; index++) {
    values[index] = vsi.readDouble();
  }

  if (pyramid != null) {
    applyDoubleArrayMetadata(field.tag, values, pyramid);
  }
  addCalibrationMetadata(field, values, tagPrefix);

  return formatValues(values);
}

private void applyDoubleArrayMetadata(
  int tag, double[] values, Pyramid pyramid)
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

private void addCalibrationMetadata(
  TagField field, double[] values, String tagPrefix)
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

private String readRgb(RandomAccessInputStream vsi, boolean bgr)
  throws Exception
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

private void applyPyramidMetadata(
  int tag, String value, String tagPrefix, Pyramid pyramid)
{
  try {
    switch (tag) {
      case STACK_TYPE:
        value = getStackType(value);
        break;
      case DEVICE_SUBTYPE:
        pyramid.deviceTypes.add(getDeviceSubtype(value));
        break;
      case DEVICE_ID:
        pyramid.deviceIDs.add(value);
        break;
      case DEVICE_NAME:
        pyramid.deviceNames.add(value);
        break;
      case DEVICE_MANUFACTURER:
        pyramid.deviceManufacturers.add(value);
        break;
      case EXPOSURE_TIME:
        applyExposureTime(value, tagPrefix, pyramid);
        break;
      case CREATION_TIME:
        if (pyramid.acquisitionTime == null) {
          pyramid.acquisitionTime = Long.parseLong(value);
        }
        break;
      case REFRACTIVE_INDEX:
        pyramid.refractiveIndex = DataTools.parseDouble(value);
        break;
      case OBJECTIVE_MAG:
        pyramid.magnification = DataTools.parseDouble(value);
        break;
      case NUMERICAL_APERTURE:
        pyramid.numericalAperture = DataTools.parseDouble(value);
        break;
      case WORKING_DISTANCE:
        pyramid.workingDistance = DataTools.parseDouble(value);
        break;
      case OBJECTIVE_NAME:
        pyramid.objectiveNames.add(value);
        break;
      case OBJECTIVE_TYPE:
        pyramid.objectiveTypes.add(Integer.parseInt(value));
        break;
      case BIT_DEPTH:
        pyramid.bitDepth = Integer.parseInt(value);
        break;
      case X_BINNING:
        pyramid.binningX = Integer.parseInt(value);
        break;
      case Y_BINNING:
        pyramid.binningY = Integer.parseInt(value);
        break;
      case CAMERA_GAIN:
        pyramid.gain = DataTools.parseDouble(value);
        break;
      case CAMERA_OFFSET:
        pyramid.offset = DataTools.parseDouble(value);
        break;
      case RED_GAIN:
        pyramid.redGain = DataTools.parseDouble(value);
        break;
      case GREEN_GAIN:
        pyramid.greenGain = DataTools.parseDouble(value);
        break;
      case BLUE_GAIN:
        pyramid.blueGain = DataTools.parseDouble(value);
        break;
      case RED_OFFSET:
        pyramid.redOffset = DataTools.parseDouble(value);
        break;
      case GREEN_OFFSET:
        pyramid.greenOffset = DataTools.parseDouble(value);
        break;
      case BLUE_OFFSET:
        pyramid.blueOffset = DataTools.parseDouble(value);
        break;
      case DEFAULT_BACKGROUND_COLOR:
        pyramid.fillColor = Byte.parseByte(value);
        break;
      case VALUE:
        applyPrefixedValue(value, tagPrefix, pyramid);
        break;
      default:
        break;
    }
  }
  catch (NumberFormatException e) {
    LOGGER.debug("Could not parse tag " + tag, e);
  }
}

private void applyExposureTime(
  String value, String tagPrefix, Pyramid pyramid)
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
  String value, String tagPrefix, Pyramid pyramid)
{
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

private String applyGeneralTagTransformations(int tag, String value) {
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
    if (foundChannelTag) {
      addDimensionIfAbsent(pyramid, "C");
    }
    else {
      foundChannelTag = true;
    }
  }
  else if (tag == DIMENSION_MEANING && storedValue != null) {
    applyDimensionMeaning(pyramid, storedValue);
  }
}

private void addDimensionIfAbsent(Pyramid pyramid, String dimension) {
  if (!pyramid.dimensionOrdering.containsValue(dimensionTag)) {
    pyramid.dimensionOrdering.put(dimension, dimensionTag);
  }
}

private void applyDimensionMeaning(Pyramid pyramid, String storedValue)
  throws FormatException
{
  int dimension;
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

private boolean isLastField(TagField field) {
  return field.nextField == 0 || field.tag == -494804095;
}

private void seekPastContainerIfPossible(
  RandomAccessInputStream vsi, long containerStart, int dataSize)
  throws Exception
{
  Long dataEnd = safeAdd(containerStart, dataSize);
  Long target = dataEnd == null ? null : safeAdd(dataEnd, 32);

  if (dataEnd != null &&
    target != null &&
    dataEnd >= 0 &&
    target < vsi.length())
  {
    vsi.seek(target);
  }
}

private boolean seekToNextField(
  RandomAccessInputStream vsi, long containerStart, long nextField)
  throws Exception
{
  Long target = safeAdd(containerStart, nextField);
  if (target == null || target < 0 || target >= vsi.length()) {
    return false;
  }

  vsi.seek(target);
  return true;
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