private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
  try {
    TagContainerHeader header = readTagContainerHeader(vsi);
    if (header == null) return;

    vsi.seek(header.fp + header.dataFieldOffset);
    if (vsi.getFilePointer() >= vsi.length()) {
      return;
    }

    LOGGER.debug("parsing {} tags from {}", header.tagCount, vsi.getFilePointer());
    if (header.tagCount > vsi.length()) {
      return;
    }

    processTagLoop(vsi, populateMetadata, tagPrefix, header.fp, header.tagCount);
  }
  catch (Exception e) {
    LOGGER.debug("Failed to read all tags", e);
  }
}

private TagContainerHeader readTagContainerHeader(RandomAccessInputStream vsi) throws IOException {
  long fp = vsi.getFilePointer();
  if (fp + 24 >= vsi.length()) {
    return null;
  }
  
  LOGGER.debug("reading tag container data from {}", vsi.getFilePointer());
  int headerSize = vsi.readShort(); // should always be 24
  int version = vsi.readShort(); // always 21321
  int volumeVersion = vsi.readInt();
  long dataFieldOffset = vsi.readLong();
  int flags = vsi.readInt();
  vsi.skipBytes(4);
  
  LOGGER.debug("  headerSize = {}", headerSize);
  LOGGER.debug("  version = {}", version);
  LOGGER.debug("  volumeVersion = {}", volumeVersion);
  LOGGER.debug("  dataFieldOffset = {}", dataFieldOffset);
  LOGGER.debug("  flags = {}", flags);

  int tagCount = flags & 0xfffffff;

  if (fp + dataFieldOffset < 0) {
    return null;
  }
  
  return new TagContainerHeader(fp, dataFieldOffset, tagCount);
}

private void processTagLoop(RandomAccessInputStream vsi, boolean populateMetadata, 
                           String tagPrefix, long fp, int tagCount) throws IOException, FormatException {
  for (int i = 0; i < tagCount; i++) {
    if (vsi.getFilePointer() + 16 >= vsi.length()) {
      break;
    }

    TagField field = readTagField(vsi, i);
    if (field == null) return;

    updateMetadataIndex(field.tag);
    
    while (metadataIndex >= pyramids.size()) {
      pyramids.add(new Pyramid());
    }

    if (shouldProcessExtendedVolume(field)) {
      processExtendedVolume(vsi, populateMetadata, tagPrefix, field, fp);
    } else {
      processRegularTag(vsi, populateMetadata, tagPrefix, field, fp);
    }

    if (inDimensionProperties) {
      processDimensionProperties(field, field.storedValue);
    }

    if (shouldStopProcessing(field, fp)) {
      return;
    }

    if (!seekToNextField(vsi, fp, field.nextField)) {
      break;
    }
  }
}

private TagField readTagField(RandomAccessInputStream vsi, int index) throws IOException {
  int fieldType = vsi.readInt();
  int tag = vsi.readInt();
  long nextField = vsi.readInt() & 0xffffffffL;
  int dataSize = vsi.readInt();

  LOGGER.debug("  tag #{}: fieldType={}, tag={}, nextField={}, dataSize={}",
    new Object[]{index, fieldType, tag, nextField, dataSize});

  boolean extraTag = ((fieldType & 0x8000000) >> 27) == 1;
  boolean extendedField = ((fieldType & 0x10000000) >> 28) == 1;
  boolean inlineData = ((fieldType & 0x40000000) >> 30) == 1;
  boolean array = (!inlineData && !extendedField) && ((fieldType & 0x20000000) >> 29) == 1;
  boolean newVolume = ((fieldType & 0x80000000) >> 31) == 1;

  int realType = fieldType & 0xffffff;
  int secondTag = -1;

  if (extraTag) {
    secondTag = vsi.readInt();
  }
  
  LOGGER.debug("  inlineData = {}", inlineData);
  LOGGER.debug("  extraTag = {}", extraTag);
  LOGGER.debug("  extendedField = {}", extendedField);
  LOGGER.debug("  realType = {}", realType);

  if (tag < 0) {
    if (!inlineData && dataSize + vsi.getFilePointer() < vsi.length()) {
      vsi.skipBytes(dataSize);
    }
    return null;
  }

  return new TagField(fieldType, tag, nextField, dataSize, realType, secondTag, 
                     extraTag, extendedField, inlineData, array, newVolume);
}

private void updateMetadataIndex(int tag) {
  if (tag == EXTERNAL_FILE_PROPERTIES && previousTag == IMAGE_FRAME_VOLUME) {
    metadataIndex++;
  } else if (tag == DOCUMENT_PROPERTIES || tag == SLIDE_PROPERTIES) {
    metadataIndex = -1;
  }
  previousTag = tag;
}

private boolean shouldProcessExtendedVolume(TagField field) {
  return field.extendedField && 
         (field.realType == NEW_VOLUME_HEADER || 
          field.realType == PROPERTY_SET_VOLUME || 
          field.realType == NEW_MDIM_VOLUME_HEADER);
}

private void processExtendedVolume(RandomAccessInputStream vsi, boolean populateMetadata, 
                                  String tagPrefix, TagField field, long fp) throws IOException {
  if (field.realType == NEW_VOLUME_HEADER) {
    processNewVolumeHeader(vsi, populateMetadata, field, fp);
  } else {
    processPropertySetVolume(vsi, populateMetadata, tagPrefix, field);
  }
}

private void processNewVolumeHeader(RandomAccessInputStream vsi, boolean populateMetadata, 
                                   TagField field, long fp) throws IOException {
  if (field.tag == DIMENSION_DESCRIPTION_VOLUME) {
    dimensionTag = field.secondTag;
    inDimensionProperties = true;
  }
  
  long endPointer = vsi.getFilePointer() + field.dataSize;
  while (vsi.getFilePointer() < endPointer && vsi.getFilePointer() < vsi.length()) {
    long start = vsi.getFilePointer();
    readTags(vsi, populateMetadata || inDimensionProperties, getVolumeName(field.tag));
    long end = vsi.getFilePointer();
    if (start >= end) {
      break;
    }
  }
  
  if (field.tag == DIMENSION_DESCRIPTION_VOLUME) {
    inDimensionProperties = false;
    foundChannelTag = false;
  }
}

private void processPropertySetVolume(RandomAccessInputStream vsi, boolean populateMetadata, 
                                     String tagPrefix, TagField field) throws IOException {
  String tagName = field.realType == NEW_MDIM_VOLUME_HEADER ? getVolumeName(field.tag) : tagPrefix;
  if (tagName.isEmpty() && field.realType == NEW_MDIM_VOLUME_HEADER) {
    tagName = getSpecialVolumeName(field.tag);
  }
  readTags(vsi, field.tag != 2037, tagName);
}

private String getSpecialVolumeName(int tag) {
  switch (tag) {
    case Z_START: return "Z start position";
    case Z_INCREMENT: return "Z increment";
    case Z_VALUE: return "Z value";
    default: return "";
  }
}

private void processRegularTag(RandomAccessInputStream vsi, boolean populateMetadata, 
                              String tagPrefix, TagField field, long fp) throws IOException, FormatException {
  String tagName = getTagName(field.tag);
  String value = field.inlineData ? String.valueOf(field.dataSize) : " ";
  Pyramid pyramid = metadataIndex < 0 ? null : pyramids.get(metadataIndex);
  field.storedValue = value;

  if (!field.inlineData && field.dataSize > 0) {
    value = readFieldValue(vsi, field, pyramid);
    field.storedValue = value;
  }

  if (metadataIndex >= 0) {
    value = processPyramidMetadata(field, value, pyramid, tagPrefix);
  }

  if (field.tag == DOCUMENT_TIME || field.tag == CREATION_TIME) {
    value = DateTools.convertDate(Long.parseLong(value) * 1000, DateTools.UNIX);
  }

  if (field.tag == HAS_EXTERNAL_FILE) {
    expectETS = Integer.parseInt(value) == 1;
  }

  if (tagName != null && populateMetadata) {
    storeMetadata(tagName, value, tagPrefix, field.tag, pyramid);
  }
}

private String readFieldValue(RandomAccessInputStream vsi, TagField field, Pyramid pyramid) throws IOException {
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
      return readTextValue(vsi, field, pyramid);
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
      return readIntegerArrayValue(vsi, field, pyramid);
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
      return readDoubleArrayValue(vsi, field, tagPrefix);
    case RGB:
      return readRGBValue(vsi);
    case BGR:
      return readBGRValue(vsi);
    default:
      return " ";
  }
}

private String readTextValue(RandomAccessInputStream vsi, TagField field, Pyramid pyramid) throws IOException {
  String value = vsi.readString(field.dataSize);
  value = DataTools.stripString(value);

  if (field.tag == CHANNEL_NAME) {
    if (pyramid != null) {
      pyramid.channelNames.add(value);
    }
  } else if (field.tag == STACK_NAME && !value.equals("0")) {
    if (pyramid != null && pyramid.name == null) {
      pyramid.name = value;
    }
  }
  return value;
}

private String readIntegerArrayValue(RandomAccessInputStream vsi, TagField field, Pyramid pyramid) throws IOException {
  int nIntValues = field.dataSize / 4;
  int[] intValues = new int[nIntValues];
  StringBuilder sb = new StringBuilder();
  if (nIntValues > 1) {
    sb.append("(");
  }
  for (int v = 0; v < nIntValues; v++) {
    intValues[v] = vsi.readInt();
    sb.append(intValues[v]);
    if (v < nIntValues - 1) {
      sb.append(", ");
    }
  }
  if (nIntValues > 1) {
    sb.append(")");
  }
  String value = sb.toString();

  if (field.tag == IMAGE_BOUNDARY) {
    if (pyramid != null && pyramid.width == null) {
      pyramid.width = intValues[2];
      pyramid.height = intValues[3];
    }
  } else if (field.tag == TILE_ORIGIN) {
    if (pyramid != null) {
      pyramid.tileOriginX = intValues[0];
      pyramid.tileOriginY = intValues[1];
    }
  }
  return value;
}

private String readDoubleArrayValue(RandomAccessInputStream vsi, TagField field, String tagPrefix) throws IOException {
  int nDoubleValues = field.dataSize / 8;
  double[] doubleValues = new double[nDoubleValues];
  StringBuilder sb = new StringBuilder();
  if (nDoubleValues > 1) {
    sb.append("(");
  }
  for (int v = 0; v < nDoubleValues; v++) {
    doubleValues[v] = vsi.readDouble();
    sb.append(doubleValues[v]);
    if (v < nDoubleValues - 1) {
      sb.append(", ");
    }
  }
  if (nDoubleValues > 1) {
    sb.append(')');
  }
  
  processSpecialDoubleValues(field, doubleValues, tagPrefix);
  return sb.toString();
}

private void processSpecialDoubleValues(TagField field, double[] doubleValues, String tagPrefix) {
  if (field.tag == VALUE && "Calibration Function ".equals(tagPrefix) && 
      field.realType == DOUBLE_2 && doubleValues.length >= 4 && (doubleValues.length % 2) == 0) {
    processCalibrationFunction(doubleValues);
  }
}

private void processCalibrationFunction(double[] doubleValues) {
  int nPairs = doubleValues.length / 2;
  double rawFirst = doubleValues[0];
  double calFirst = doubleValues[1];
  double rawLast = doubleValues[2 * (nPairs - 1)];
  double calLast = doubleValues[2 * (nPairs - 1) + 1];
  double dRaw = rawLast - rawFirst;
  if (Math.abs(dRaw) > Constants.EPSILON) {
    double slope = (calLast - calFirst) / dRaw;
    addGlobalMeta("Calibration Function Slope", slope);
    addGlobalMeta("Calibration Function Origin", calFirst);
    addGlobalMeta("Calibration Function Final", calLast);
    addGlobalMeta("Calibration Function NPoints", nPairs);
  }
}

private String readRGBValue(RandomAccessInputStream vsi) throws IOException {
  int red = vsi.read();
  int green = vsi.read();
  int blue = vsi.read();
  return "red = " + red + ", green = " + green + ", blue = " + blue;
}

private String readBGRValue(RandomAccessInputStream vsi) throws IOException {
  int blue = vsi.read();
  int green = vsi.read();
  int red = vsi.read();
  return "red = " + red + ", green = " + green + ", blue = " + blue;
}

private String processPyramidMetadata(TagField field, String value, Pyramid pyramid, String tagPrefix) {
  try {
    switch (field.tag) {
      case STACK_TYPE:
        return getStackType(value);
      case DEVICE_SUBTYPE:
        String subtype = getDeviceSubtype(value);
        pyramid.deviceTypes.add(subtype);
        return subtype;
      case DEVICE_ID:
        pyramid.deviceIDs.add(value);
        return value;
      case DEVICE_NAME:
        pyramid.deviceNames.add(value);
        return value;
      case DEVICE_MANUFACTURER:
        pyramid.deviceManufacturers.add(value);
        return value;
      case EXPOSURE_TIME:
        if (tagPrefix.length() == 0) {
          pyramid.exposureTimes.add(Long.parseLong(value));
        } else {
          pyramid.defaultExposureTime = Long.parseLong(value);
          pyramid.otherExposureTimes.add(pyramid.defaultExposureTime);
        }
        return value;
      case CREATION_TIME:
        if (pyramid.acquisitionTime == null) {
          pyramid.acquisitionTime = Long.parseLong(value);
        }
        return value;
      case REFRACTIVE_INDEX:
        pyramid.refractiveIndex = DataTools.parseDouble(value);
        return value;
      case OBJECTIVE_MAG:
        pyramid.magnification = DataTools.parseDouble(value);
        return value;
      case NUMERICAL_APERTURE:
        pyramid.numericalAperture = DataTools.parseDouble(value);
        return value;
      case WORKING_DISTANCE:
        pyramid.workingDistance = DataTools.parseDouble(value);
        return value;
      case OBJECTIVE_NAME:
        pyramid.objectiveNames.add(value);
        return value;
      case OBJECTIVE_TYPE:
        pyramid.objectiveTypes.add(Integer.parseInt(value));
        return value;
      case BIT_DEPTH:
        pyramid.bitDepth = Integer.parseInt(value);
        return value;
      case X_BINNING:
        pyramid.binningX = Integer.parseInt(value);
        return value;
      case Y_BINNING:
        pyramid.binningY = Integer.parseInt(value);
        return value;
      case CAMERA_GAIN:
        pyramid.gain = DataTools.parseDouble(value);
        return value;
      case CAMERA_OFFSET:
        pyramid.offset = DataTools.parseDouble(value);
        return value;
      case RED_GAIN:
        pyramid.redGain = DataTools.parseDouble(value);
        return value;
      case GREEN_GAIN:
        pyramid.greenGain = DataTools.parseDouble(value);
        return value;
      case BLUE_GAIN:
        pyramid.blueGain = DataTools.parseDouble(value);
        return value;
      case RED_OFFSET:
        pyramid.redOffset = DataTools.parseDouble(value);
        return value;
      case GREEN_OFFSET:
        pyramid.greenOffset = DataTools.parseDouble(value);
        return value;
      case BLUE_OFFSET:
        pyramid.blueOffset = DataTools.parseDouble(value);
        return value;
      case DEFAULT_BACKGROUND_COLOR:
        pyramid.fillColor = Byte.parseByte(value);
        return value;
      case VALUE:
        return processValueTag(field, value, pyramid, tagPrefix);
      default:
        return value;
    }
  } catch (NumberFormatException e) {
    LOGGER.debug("Could not parse tag " + field.tag, e);
    return value;
  }
}

private String processValueTag(TagField field, String value, Pyramid pyramid, String tagPrefix) {
  if ("Channel Wavelength ".equals(tagPrefix)) {
    pyramid.channelWavelengths.add(DataTools.parseDouble(value));
  } else if (tagPrefix.startsWith("Objective Working Distance")) {
    pyramid.workingDistance = DataTools.parseDouble(value);
  } else if ("Z start position".equals(tagPrefix)) {
    pyramid.zStart = DataTools.parseDouble(value);
  } else if ("Z increment".equals(tagPrefix)) {
    pyramid.zIncrement = DataTools.parseDouble(value);
  } else if ("Z value".equals(tagPrefix)) {
    pyramid.zValues.add(DataTools.parseDouble(value));
  } else if ("Timestamp ".equals(tagPrefix)) {
    pyramid.tValues.add(DataTools.parseDouble(value));
  }
  return value;
}

private void storeMetadata(String tagName, String value, String tagPrefix, int tag, Pyramid pyramid) {
  if (metadataIndex >= 0) {
    addMetaList(tagPrefix + tagName, value, pyramids.get(metadataIndex).originalMetadata);
  } else if (tag != VALUE || tagPrefix.length() > 0) {
    addGlobalMetaList(tagPrefix + tagName, value);
  }
  
  if ("Channel Wavelength Value".equals(tagPrefix + tagName)) {
    channelCount++;
  } else if ("Z valueValue".equals(tagPrefix + tagName)) {
    zCount++;
  }
}

private void processDimensionProperties(TagField field, String storedValue) {
  Pyramid p = pyramids.get(metadataIndex);
  if (field.tag == Z_START && !p.dimensionOrdering.containsValue(dimensionTag)) {
    p.dimensionOrdering.put("Z", dimensionTag);
  } else if ((field.tag == TIME_START || field.tag == DIMENSION_VALUE_ID) &&
             !p.dimensionOrdering.containsValue(dimensionTag)) {
    p.dimensionOrdering.put("T", dimensionTag);
  } else if (field.tag == LAMBDA_START &&
             !p.dimensionOrdering.containsValue(dimensionTag)) {
    p.dimensionOrdering.put("L", dimensionTag);
  } else if (field.tag == CHANNEL_PROPERTIES && foundChannelTag &&
             !p.dimensionOrdering.containsValue(dimensionTag)) {
    p.dimensionOrdering.put("C", dimensionTag);
  } else if (field.tag == CHANNEL_PROPERTIES) {
    foundChannelTag = true;
  } else if (field.tag == DIMENSION_MEANING && storedValue != null) {
    processDimensionMeaning(p, storedValue);
  }
}

private void processDimensionMeaning(Pyramid p, String storedValue) {
  int dimension = -1;
  try {
    dimension = Integer.parseInt(storedValue);
  } catch (NumberFormatException e) {}
  
  switch (dimension) {
    case Z:
      p.dimensionOrdering.put("Z", dimensionTag);
      break;
    case T:
      p.dimensionOrdering.put("T", dimensionTag);
      break;
    case LAMBDA:
      p.dimensionOrdering.put("L", dimensionTag);
      break;
    case C:
      p.dimensionOrdering.put("C", dimensionTag);
      break;
    case PHASE:
      p.dimensionOrdering.put("P", dimensionTag);
      break;
    default:
      throw new RuntimeException("Invalid dimension: " + dimension);
  }
}

private boolean shouldStopProcessing(TagField field, long fp) {
  return field.nextField == 0 || field.tag == -494804095;
}

private boolean seekToNextField(RandomAccessInputStream vsi, long fp, long nextField) {
  try {
    if (fp + nextField < vsi.length() && fp + nextField >= 0) {
      vsi.seek(fp + nextField);
      return true;
    }
    return false;
  } catch (IOException e) {
    return false;
  }
}

private static class TagContainerHeader {
  final long fp;
  final long dataFieldOffset;
  final int tagCount;

  TagContainerHeader(long fp, long dataFieldOffset, int tagCount) {
    this.fp = fp;
    this.dataFieldOffset = dataFieldOffset;
    this.tagCount = tagCount;
  }
}

private static class TagField {
  final int fieldType;
  final int tag;
  final long nextField;
  final int dataSize;
  final int realType;
  final int secondTag;
  final boolean extraTag;
  final boolean extendedField;
  final boolean inlineData;
  final boolean array;
  final boolean newVolume;
  String storedValue;

  TagField(int fieldType, int tag, long nextField, int dataSize, int realType, 
           int secondTag, boolean extraTag, boolean extendedField, 
           boolean inlineData, boolean array, boolean newVolume) {
    this.fieldType = fieldType;
    this.tag = tag;
    this.nextField = nextField;
    this.dataSize = dataSize;
    this.realType = realType;
    this.secondTag = secondTag;
    this.extraTag = extraTag;
    this.extendedField = extendedField;
    this.inlineData = inlineData;
    this.array = array;
    this.newVolume = newVolume;
  }
}