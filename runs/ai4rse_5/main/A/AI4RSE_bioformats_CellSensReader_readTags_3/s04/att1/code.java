private void readTags(
    RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix)
{
  try {
    TagContainer container = readTagContainer(vsi);
    if (container == null) {
      return;
    }

    for (int i = 0; i < container.tagCount; i++) {
      if (!hasTagHeader(vsi)) {
        break;
      }

      TagField field = readTagField(vsi, i);
      if (field.tag < 0) {
        skipInvalidTagData(vsi, field);
        return;
      }

      updateMetadataIndex(field.tag);
      Pyramid pyramid = getCurrentPyramid();

      String storedValue = null;
      if (isNestedField(field)) {
        readNestedField(vsi, field, populateMetadata, tagPrefix);
      }
      else {
        storedValue = readScalarField(
          vsi, field, pyramid, populateMetadata, tagPrefix);
      }

      updateDimensionOrdering(field.tag, storedValue);

      if (!seekToNextField(vsi, container.start, field)) {
        return;
      }
    }
  }
  catch (Exception e) {
    LOGGER.debug("Failed to read all tags", e);
  }
}

private TagContainer readTagContainer(RandomAccessInputStream vsi)
  throws Exception
{
  long start = vsi.getFilePointer();
  long length = vsi.length();
  if (start < 0 || start > length - 24 || start + 24 >= length) {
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

  int tagCount = flags & 0x0fffffff;
  long dataPosition = safeAdd(start, dataFieldOffset);
  if (dataPosition < 0 || dataPosition >= length || tagCount > length) {
    return null;
  }

  vsi.seek(dataPosition);
  LOGGER.debug("parsing {} tags from {}", tagCount, dataPosition);
  return new TagContainer(start, tagCount);
}

private boolean hasTagHeader(RandomAccessInputStream vsi) throws Exception {
  long position = vsi.getFilePointer();
  long length = vsi.length();
  return position >= 0 && position <= length - 16 &&
    position + 16 < length;
}

private TagField readTagField(RandomAccessInputStream vsi, int index)
  throws Exception
{
  int fieldType = vsi.readInt();
  int tag = vsi.readInt();
  long nextField = vsi.readInt() & 0xffffffffL;
  int dataSize = vsi.readInt();

  boolean extraTag = (fieldType & 0x08000000) != 0;
  boolean extendedField = (fieldType & 0x10000000) != 0;
  boolean inlineData = (fieldType & 0x40000000) != 0;
  int realType = fieldType & 0x00ffffff;
  int secondTag = extraTag ? vsi.readInt() : -1;

  LOGGER.debug(
    "  tag #{}: fieldType={}, tag={}, nextField={}, dataSize={}",
    new Object[] {index, fieldType, tag, nextField, dataSize});
  LOGGER.debug("  inlineData = {}", inlineData);
  LOGGER.debug("  extraTag = {}", extraTag);
  LOGGER.debug("  extendedField = {}", extendedField);
  LOGGER.debug("  realType = {}", realType);

  return new TagField(
    tag, nextField, dataSize, realType, secondTag, inlineData, extendedField);
}

private void skipInvalidTagData(RandomAccessInputStream vsi, TagField field)
  throws Exception
{
  if (field.inlineData || field.dataSize <= 0) {
    return;
  }

  long end = safeAdd(vsi.getFilePointer(), field.dataSize);
  if (end >= 0 && end < vsi.length()) {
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

private boolean isNestedField(TagField field) {
  return field.extendedField &&
    (field.realType == NEW_VOLUME_HEADER ||
     field.realType == PROPERTY_SET_VOLUME ||
     field.realType == NEW_MDIM_VOLUME_HEADER);
}

private void readNestedField(
    RandomAccessInputStream vsi,
    TagField field,
    boolean populateMetadata,
    String tagPrefix) throws Exception
{
  if (field.realType == NEW_VOLUME_HEADER) {
    readVolumeHeader(vsi, field, populateMetadata);
    return;
  }

  String nestedPrefix = field.realType == NEW_MDIM_VOLUME_HEADER ?
    getNestedVolumeName(field.tag) : tagPrefix;

  readTags(vsi, field.tag != 2037, nestedPrefix);
}

private void readVolumeHeader(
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
    long endPointer = safeAdd(vsi.getFilePointer(), field.dataSize);
    if (endPointer < 0) {
      return;
    }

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
    if (dimensionDescription) {
      inDimensionProperties = false;
      foundChannelTag = false;
    }
  }
}

private String getNestedVolumeName(int tag) {
  String tagName = getVolumeName(tag);
  if (tagName == null) {
    tagName = "";
  }

  if (!tagName.isEmpty()) {
    return tagName;
  }

  switch (tag) {
    case Z_START:
      return "Z start position";
    case Z_INCREMENT:
      return "Z increment";
    case Z_VALUE:
      return "Z value";
    default:
      return tagName;
  }
}

private String readScalarField(
    RandomAccessInputStream vsi,
    TagField field,
    Pyramid pyramid,
    boolean populateMetadata,
    String tagPrefix) throws Exception
{
  String tagName = getTagName(field.tag);
  String value = field.inlineData ?
    String.valueOf(field.dataSize) :
    readFieldValue(vsi, field, pyramid, tagPrefix);

  if (pyramid != null) {
    applyPyramidMetadata(field.tag, value, pyramid, tagPrefix);
  }

  value = applyGeneralTagMetadata(field.tag, value);
  storeTagMetadata(
    field.tag, tagName, value, populateMetadata, tagPrefix, pyramid);
  return value;
}

private String readFieldValue(
    RandomAccessInputStream vsi,
    TagField field,
    Pyramid pyramid,
    String tagPrefix) throws Exception
{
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

private String readIntegerValues(
    RandomAccessInputStream vsi, TagField field, Pyramid pyramid)
  throws Exception
{
  int[] values = new int[field.dataSize / 4];
  for (int i = 0; i < values.length; i++) {
    values[i] = vsi.readInt();
  }

  if (pyramid != null) {
    applyIntegerArrayMetadata(field.tag, values, pyramid);
  }

  return formatValues(values);
}

private void applyIntegerArrayMetadata(
    int tag, int[] values, Pyramid pyramid)
{
  if (tag == IMAGE_BOUNDARY && values.length >= 4 && pyramid.width == null) {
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
  for (int i = 0; i < values.length; i++) {
    values[i] = vsi.readDouble();
  }

  if (pyramid != null) {
    applyDoubleArrayMetadata(field.tag, values, pyramid);
  }
  applyCalibrationMetadata(field, values, tagPrefix);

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

private void applyCalibrationMetadata(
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

private void applyPyramidMetadata(
    int tag, String value, Pyramid pyramid, String tagPrefix)
{
  try {
    if (tag == VALUE) {
      applyPrefixedValue(value, pyramid, tagPrefix);
      return;
    }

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
        applyExposureTime(value, pyramid, tagPrefix);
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
      default:
        break;
    }
  }
  catch (NumberFormatException e) {
    LOGGER.debug("Could not parse tag " + tag, e);
  }
}

private void applyExposureTime(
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

private String applyGeneralTagMetadata(int tag, String value) {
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
    String tagPrefix,
    Pyramid pyramid)
{
  if (tagName == null || !populateMetadata) {
    return;
  }

  String metadataName = tagPrefix + tagName;
  if (pyramid != null) {
    addMetaList(metadataName, value, pyramid.originalMetadata);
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
  if (!inDimensionProperties || metadataIndex < 0 ||
    metadataIndex >= pyramids.size())
  {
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

private boolean seekToNextField(
    RandomAccessInputStream vsi, long containerStart, TagField field)
  throws Exception
{
  if (field.nextField == 0 || field.tag == -494804095) {
    long position = safeAdd(containerStart, (long) field.dataSize + 32);
    if (position >= 0 && position < vsi.length()) {
      vsi.seek(position);
    }
    return false;
  }

  long position = safeAdd(containerStart, field.nextField);
  if (position < 0 || position >= vsi.length()) {
    return false;
  }

  vsi.seek(position);
  return true;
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

private static final class TagContainer {
  private final long start;
  private final int tagCount;

  private TagContainer(long start, int tagCount) {
    this.start = start;
    this.tagCount = tagCount;
  }
}

private static final class TagField {
  private final int tag;
  private final long nextField;
  private final int dataSize;
  private final int realType;
  private final int secondTag;
  private final boolean inlineData;
  private final boolean extendedField;

  private TagField(
      int tag,
      long nextField,
      int dataSize,
      int realType,
      int secondTag,
      boolean inlineData,
      boolean extendedField)
  {
    this.tag = tag;
    this.nextField = nextField;
    this.dataSize = dataSize;
    this.realType = realType;
    this.secondTag = secondTag;
    this.inlineData = inlineData;
    this.extendedField = extendedField;
  }
}