private void readTags(
    RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix)
  {
    try {
      long containerOffset = vsi.getFilePointer();
      TagContainerHeader header = readTagContainerHeader(vsi, containerOffset);
      if (header == null || !seekToTagData(vsi, containerOffset, header)) {
        return;
      }

      LOGGER.debug("parsing {} tags from {}", header.tagCount,
        vsi.getFilePointer());

      for (int i = 0; i < header.tagCount; i++) {
        if (!hasRemaining(vsi, 16)) {
          break;
        }

        TagField field = readTagField(vsi, i);
        if (field.tag < 0) {
          skipInvalidTagData(vsi, field);
          return;
        }

        updateMetadataIndex(field.tag);
        Pyramid pyramid = getCurrentPyramid();

        String storedValue;
        if (field.isNewVolumeHeader()) {
          readNestedVolume(vsi, field, populateMetadata);
          storedValue = null;
        }
        else if (field.isPropertySetVolume()) {
          readPropertySet(vsi, field, tagPrefix);
          storedValue = null;
        }
        else {
          storedValue = readAndProcessValue(
            vsi, field, pyramid, populateMetadata, tagPrefix);
        }

        updateDimensionOrdering(field.tag, storedValue);

        if (!seekToNextField(vsi, containerOffset, field)) {
          return;
        }
      }
    }
    catch (Exception e) {
      LOGGER.debug("Failed to read all tags", e);
    }
  }

  private TagContainerHeader readTagContainerHeader(
    RandomAccessInputStream vsi, long containerOffset) throws IOException
  {
    if (containerOffset + 24 >= vsi.length()) {
      return null;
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

    return new TagContainerHeader(dataFieldOffset, flags & 0x0fffffff);
  }

  private boolean seekToTagData(
    RandomAccessInputStream vsi, long containerOffset,
    TagContainerHeader header) throws IOException
  {
    long tagDataOffset = containerOffset + header.dataFieldOffset;
    if (tagDataOffset < 0 || header.tagCount > vsi.length()) {
      return false;
    }

    vsi.seek(tagDataOffset);
    return vsi.getFilePointer() < vsi.length();
  }

  private TagField readTagField(RandomAccessInputStream vsi, int index)
    throws IOException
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

  private void skipInvalidTagData(
    RandomAccessInputStream vsi, TagField field) throws IOException
  {
    if (!field.inlineData && field.dataSize + vsi.getFilePointer() <
      vsi.length())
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

  private void readNestedVolume(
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
      readTags(vsi, populateMetadata || inDimensionProperties,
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

  private void readPropertySet(
    RandomAccessInputStream vsi, TagField field, String tagPrefix)
  {
    String nestedPrefix = field.realType == NEW_MDIM_VOLUME_HEADER ?
      getVolumeName(field.tag) : tagPrefix;

    if (nestedPrefix.isEmpty() &&
      field.realType == NEW_MDIM_VOLUME_HEADER)
    {
      nestedPrefix = getPositionTagName(field.tag);
    }

    readTags(vsi, field.tag != 2037, nestedPrefix);
  }

  private String getPositionTagName(int tag) {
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

  private String readAndProcessValue(
    RandomAccessInputStream vsi, TagField field, Pyramid pyramid,
    boolean populateMetadata, String tagPrefix) throws Exception
  {
    String tagName = getTagName(field.tag);
    String value = field.inlineData ?
      String.valueOf(field.dataSize) : " ";

    if (!field.inlineData && field.dataSize > 0) {
      value = readTagValue(vsi, field, pyramid, tagPrefix);
    }

    if (pyramid != null) {
      value = updatePyramidMetadata(
        field.tag, value, pyramid, tagPrefix);
    }

    value = updateGlobalTagState(field.tag, value);
    storeTagMetadata(
      field.tag, tagName, value, populateMetadata, tagPrefix);

    return value;
  }

  private String readTagValue(
    RandomAccessInputStream vsi, TagField field, Pyramid pyramid,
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
    throws IOException
  {
    String value = DataTools.stripString(vsi.readString(field.dataSize));

    if (pyramid == null) {
      return value;
    }

    if (field.tag == CHANNEL_NAME) {
      pyramid.channelNames.add(value);
    }
    else if (field.tag == STACK_NAME && !"0".equals(value) &&
      pyramid.name == null)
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
      updateIntegerGeometry(field.tag, values, pyramid);
    }

    return formatValues(values);
  }

  private void updateIntegerGeometry(
    int tag, int[] values, Pyramid pyramid)
  {
    if (tag == IMAGE_BOUNDARY && pyramid.width == null &&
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
    RandomAccessInputStream vsi, TagField field, Pyramid pyramid,
    String tagPrefix) throws IOException
  {
    double[] values = new double[field.dataSize / 8];
    for (int i = 0; i < values.length; i++) {
      values[i] = vsi.readDouble();
    }

    if (pyramid != null) {
      updateDoubleGeometry(field.tag, values, pyramid);
    }
    addCalibrationMetadata(field, values, tagPrefix);

    return formatValues(values);
  }

  private void updateDoubleGeometry(
    int tag, double[] values, Pyramid pyramid)
  {
    if (tag == RWC_FRAME_SCALE && pyramid.physicalSizeX == null &&
      values.length >= 2)
    {
      pyramid.physicalSizeX = values[0];
      pyramid.physicalSizeY = values[1];
    }
    else if (tag == RWC_FRAME_ORIGIN && pyramid.originX == null &&
      values.length >= 2)
    {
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

  private String readColor(
    RandomAccessInputStream vsi, boolean bgr) throws IOException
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

  private String updatePyramidMetadata(
    int tag, String value, Pyramid pyramid, String tagPrefix)
  {
    try {
      if (tag == STACK_TYPE) {
        return getStackType(value);
      }
      if (tag == DEVICE_SUBTYPE) {
        value = getDeviceSubtype(value);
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
        updatePrefixedValue(value, pyramid, tagPrefix);
      }
    }
    catch (NumberFormatException e) {
      LOGGER.debug("Could not parse tag " + tag, e);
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

  private void updatePrefixedValue(
    String value, Pyramid pyramid, String tagPrefix)
  {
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

  private String updateGlobalTagState(int tag, String value) {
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
    int tag, String tagName, String value, boolean populateMetadata,
    String tagPrefix)
  {
    if (tagName == null || !populateMetadata) {
      return;
    }

    String metadataName = tagPrefix + tagName;
    if (metadataIndex >= 0) {
      addMetaList(metadataName, value,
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
    if (!inDimensionProperties) {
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
      addDimensionMeaning(pyramid, storedValue);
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

    String dimensionName;
    switch (dimension) {
      case Z:
        dimensionName = "Z";
        break;
      case T:
        dimensionName = "T";
        break;
      case LAMBDA:
        dimensionName = "L";
        break;
      case C:
        dimensionName = "C";
        break;
      case PHASE:
        dimensionName = "P";
        break;
      default:
        throw new FormatException("Invalid dimension: " + dimension);
    }

    pyramid.dimensionOrdering.put(dimensionName, dimensionTag);
  }

  private boolean seekToNextField(
    RandomAccessInputStream vsi, long containerOffset, TagField field)
    throws IOException
  {
    if (field.nextField == 0 || field.tag == -494804095) {
      long trailingOffset = containerOffset + field.dataSize + 32L;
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

  private boolean hasRemaining(
    RandomAccessInputStream vsi, int byteCount) throws IOException
  {
    return vsi.getFilePointer() + byteCount < vsi.length();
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

    private boolean isNewVolumeHeader() {
      return extendedField && realType == NEW_VOLUME_HEADER;
    }

    private boolean isPropertySetVolume() {
      return extendedField &&
        (realType == PROPERTY_SET_VOLUME ||
         realType == NEW_MDIM_VOLUME_HEADER);
    }
  }