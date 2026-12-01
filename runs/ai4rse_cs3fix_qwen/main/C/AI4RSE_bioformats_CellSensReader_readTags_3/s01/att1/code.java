private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
    try {
        TagContainerHeader header = readTagContainerHeader(vsi);
        if (header == null) return;

        int tagCount = header.flags & 0xfffffff;
        if (isInvalidTagCount(tagCount, vsi)) return;

        vsi.seek(header.fp + header.dataFieldOffset);
        if (isStreamPositionInvalid(vsi)) return;

        processTags(vsi, populateMetadata, tagPrefix, tagCount, header.fp);
    } catch (Exception e) {
        LOGGER.debug("Failed to read all tags", e);
    }
}

private TagContainerHeader readTagContainerHeader(RandomAccessInputStream vsi) throws IOException {
    long fp = vsi.getFilePointer();
    if (fp + 24 >= vsi.length()) {
        return null;
    }
    
    LOGGER.debug("reading tag container data from {}", vsi.getFilePointer());
    int headerSize = vsi.readShort();
    int version = vsi.readShort();
    int volumeVersion = vsi.readInt();
    long dataFieldOffset = vsi.readLong();
    int flags = vsi.readInt();
    vsi.skipBytes(4);
    
    logHeaderInfo(headerSize, version, volumeVersion, dataFieldOffset, flags);
    
    return new TagContainerHeader(fp, headerSize, version, volumeVersion, dataFieldOffset, flags);
}

private void logHeaderInfo(int headerSize, int version, int volumeVersion, long dataFieldOffset, int flags) {
    LOGGER.debug("  headerSize = {}", headerSize);
    LOGGER.debug("  version = {}", version);
    LOGGER.debug("  volumeVersion = {}", volumeVersion);
    LOGGER.debug("  dataFieldOffset = {}", dataFieldOffset);
    LOGGER.debug("  flags = {}", flags);
}

private boolean isInvalidTagCount(int tagCount, RandomAccessInputStream vsi) {
    return tagCount > vsi.length();
}

private boolean isStreamPositionInvalid(RandomAccessInputStream vsi) throws IOException {
    return vsi.getFilePointer() >= vsi.length();
}

private void processTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix, 
                        int tagCount, long headerFp) throws IOException {
    LOGGER.debug("parsing {} tags from {}", tagCount, vsi.getFilePointer());

    for (int i = 0; i < tagCount; i++) {
        if (shouldBreakTagProcessing(vsi)) {
            break;
        }

        TagFieldData fieldData = readTagFieldData(vsi, i);
        if (fieldData == null) continue;

        updateMetadataIndex(fieldData.tag);
        
        if (shouldProcessExtendedVolume(fieldData)) {
            processExtendedVolume(vsi, populateMetadata, tagPrefix, fieldData, headerFp);
        } else if (shouldProcessPropertySetVolume(fieldData)) {
            processPropertySetVolume(vsi, tagPrefix, fieldData);
        } else {
            processStandardTag(vsi, populateMetadata, tagPrefix, fieldData, headerFp);
        }

        if (shouldReturnEarly(fieldData, headerFp, vsi)) {
            return;
        }

        if (shouldBreakLoop(fieldData, headerFp, vsi)) {
            break;
        }
    }
}

private boolean shouldBreakTagProcessing(RandomAccessInputStream vsi) throws IOException {
    return vsi.getFilePointer() + 16 >= vsi.length();
}

private TagFieldData readTagFieldData(RandomAccessInputStream vsi, int index) throws IOException {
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
    
    logFieldFlags(inlineData, extraTag, extendedField, realType);
    
    return new TagFieldData(fieldType, tag, nextField, dataSize, realType, 
                           extraTag, extendedField, inlineData, array, newVolume, secondTag);
}

private void logFieldFlags(boolean inlineData, boolean extraTag, boolean extendedField, int realType) {
    LOGGER.debug("  inlineData = {}", inlineData);
    LOGGER.debug("  extraTag = {}", extraTag);
    LOGGER.debug("  extendedField = {}", extendedField);
    LOGGER.debug("  realType = {}", realType);
}

private void updateMetadataIndex(int tag) {
    if (tag == EXTERNAL_FILE_PROPERTIES && previousTag == IMAGE_FRAME_VOLUME) {
        metadataIndex++;
    } else if (tag == DOCUMENT_PROPERTIES || tag == SLIDE_PROPERTIES) {
        metadataIndex = -1;
    }
    previousTag = tag;

    while (metadataIndex >= pyramids.size()) {
        pyramids.add(new Pyramid());
    }
}

private boolean shouldProcessExtendedVolume(TagFieldData fieldData) {
    return fieldData.extendedField && fieldData.realType == NEW_VOLUME_HEADER;
}

private boolean shouldProcessPropertySetVolume(TagFieldData fieldData) {
    return fieldData.extendedField && 
           (fieldData.realType == PROPERTY_SET_VOLUME || fieldData.realType == NEW_MDIM_VOLUME_HEADER);
}

private void processExtendedVolume(RandomAccessInputStream vsi, boolean populateMetadata, 
                                 String tagPrefix, TagFieldData fieldData, long headerFp) throws IOException {
    if (fieldData.tag == DIMENSION_DESCRIPTION_VOLUME) {
        dimensionTag = fieldData.secondTag;
        inDimensionProperties = true;
    }
    
    long endPointer = vsi.getFilePointer() + fieldData.dataSize;
    processVolumeTags(vsi, populateMetadata, fieldData.tag, endPointer);
    
    if (fieldData.tag == DIMENSION_DESCRIPTION_VOLUME) {
        inDimensionProperties = false;
        foundChannelTag = false;
    }
}

private void processVolumeTags(RandomAccessInputStream vsi, boolean populateMetadata, 
                              int tag, long endPointer) throws IOException {
    while (vsi.getFilePointer() < endPointer && vsi.getFilePointer() < vsi.length()) {
        long start = vsi.getFilePointer();
        readTags(vsi, populateMetadata || inDimensionProperties, getVolumeName(tag));
        long end = vsi.getFilePointer();
        if (start >= end) {
            break;
        }
    }
}

private void processPropertySetVolume(RandomAccessInputStream vsi, String tagPrefix, 
                                    TagFieldData fieldData) throws IOException {
    long start = vsi.getFilePointer();
    String tagName = fieldData.realType == NEW_MDIM_VOLUME_HEADER ? getVolumeName(fieldData.tag) : tagPrefix;
    
    if (tagName.isEmpty() && fieldData.realType == NEW_MDIM_VOLUME_HEADER) {
        tagName = getPropertyNameForTag(fieldData.tag);
    }
    
    readTags(vsi, fieldData.tag != 2037, tagName);
}

private String getPropertyNameForTag(int tag) {
    switch (tag) {
        case Z_START: return "Z start position";
        case Z_INCREMENT: return "Z increment";
        case Z_VALUE: return "Z value";
        default: return "";
    }
}

private void processStandardTag(RandomAccessInputStream vsi, boolean populateMetadata, 
                              String tagPrefix, TagFieldData fieldData, long headerFp) throws IOException {
    String tagName = getTagName(fieldData.tag);
    String value = fieldData.inlineData ? String.valueOf(fieldData.dataSize) : " ";
    String storedValue = null;

    Pyramid pyramid = metadataIndex < 0 ? null : pyramids.get(metadataIndex);

    if (!fieldData.inlineData && fieldData.dataSize > 0) {
        value = readTagValue(vsi, fieldData, pyramid);
    }

    processPyramidMetadata(fieldData, value, pyramid, tagPrefix);
    value = processSpecialTags(fieldData, value);
    processDimensionProperties(fieldData, storedValue);
    
    storedValue = value;
}

private String readTagValue(RandomAccessInputStream vsi, TagFieldData fieldData, Pyramid pyramid) throws IOException {
    switch (fieldData.realType) {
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
            int intValue = vsi.readInt();
            return String.valueOf(intValue);
        case LONG:
        case ULONG:
        case TIMESTAMP:
            long longValue = vsi.readLong();
            return String.valueOf(longValue);
        case FLOAT:
            return String.valueOf(vsi.readFloat());
        case DOUBLE:
        case DATE:
            return String.valueOf(vsi.readDouble());
        case BOOLEAN:
            return Boolean.valueOf(vsi.readBoolean()).toString();
        case TCHAR:
        case UNICODE_TCHAR:
            return readStringTagValue(vsi, fieldData.dataSize, pyramid);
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
            return readIntArrayTagValue(vsi, fieldData.dataSize, pyramid, fieldData.tag);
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
            return readDoubleArrayTagValue(vsi, fieldData.dataSize, pyramid, fieldData.tag, tagPrefix, fieldData.realType);
        case RGB:
            return readRGBTagValue(vsi);
        case BGR:
            return readBGRTagValue(vsi);
        default:
            skipUnknownTag(vsi, fieldData.dataSize);
            return "";
    }
}

private String readStringTagValue(RandomAccessInputStream vsi, int dataSize, Pyramid pyramid) throws IOException {
    String value = vsi.readString(dataSize);
    value = DataTools.stripString(value);
    return value;
}

private String readIntArrayTagValue(RandomAccessInputStream vsi, int dataSize, Pyramid pyramid, int tag) throws IOException {
    int nIntValues = dataSize / 4;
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
    
    updatePyramidWithIntValues(pyramid, tag, intValues);
    return sb.toString();
}

private void updatePyramidWithIntValues(Pyramid pyramid, int tag, int[] intValues) {
    if (tag == IMAGE_BOUNDARY) {
        if (pyramid != null && pyramid.width == null) {
            pyramid.width = intValues[2];
            pyramid.height = intValues[3];
        }
    } else if (tag == TILE_ORIGIN) {
        if (pyramid != null) {
            pyramid.tileOriginX = intValues[0];
            pyramid.tileOriginY = intValues[1];
        }
    }
}

private String readDoubleArrayTagValue(RandomAccessInputStream vsi, int dataSize, Pyramid pyramid, 
                                     int tag, String tagPrefix, int realType) throws IOException {
    int nDoubleValues = dataSize / 8;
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
    
    updatePyramidWithDoubleValues(pyramid, tag, tagPrefix, realType, doubleValues, nDoubleValues);
    return sb.toString();
}

private void updatePyramidWithDoubleValues(Pyramid pyramid, int tag, String tagPrefix, int realType, 
                                         double[] doubleValues, int nDoubleValues) {
    if (tag == RWC_FRAME_SCALE) {
        if (pyramid != null && pyramid.physicalSizeX == null) {
            pyramid.physicalSizeX = doubleValues[0];
            pyramid.physicalSizeY = doubleValues[1];
        }
    } else if (tag == RWC_FRAME_ORIGIN) {
        if (pyramid != null && pyramid.originX == null) {
            pyramid.originX = doubleValues[0];
            pyramid.originY = doubleValues[1];
        }
    } else if (tag == VALUE && "Calibration Function ".equals(tagPrefix) && realType == DOUBLE_2 &&
               nDoubleValues >= 4 && (nDoubleValues % 2) == 0) {
        processCalibrationFunction(doubleValues, nDoubleValues);
    }
}

private void processCalibrationFunction(double[] doubleValues, int nDoubleValues) {
    int nPairs = nDoubleValues / 2;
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

private String readRGBTagValue(RandomAccessInputStream vsi) throws IOException {
    int red = vsi.read();
    int green = vsi.read();
    int blue = vsi.read();
    return "red = " + red + ", green = " + green + ", blue = " + blue;
}

private String readBGRTagValue(RandomAccessInputStream vsi) throws IOException {
    int blue = vsi.read();
    int green = vsi.read();
    int red = vsi.read();
    return "red = " + red + ", green = " + green + ", blue = " + blue;
}

private void skipUnknownTag(RandomAccessInputStream vsi, int dataSize) throws IOException {
    if (dataSize + vsi.getFilePointer() < vsi.length()) {
        vsi.skipBytes(dataSize);
    }
}

private void processPyramidMetadata(TagFieldData fieldData, String value, Pyramid pyramid, String tagPrefix) {
    if (metadataIndex >= 0 && pyramid != null) {
        try {
            updatePyramidFromTag(fieldData.tag, value, pyramid, tagPrefix);
        } catch (NumberFormatException e) {
            LOGGER.debug("Could not parse tag " + fieldData.tag, e);
        }
    }
}

private void updatePyramidFromTag(int tag, String value, Pyramid pyramid, String tagPrefix) {
    switch (tag) {
        case STACK_TYPE:
            value = getStackType(value);
            break;
        case DEVICE_SUBTYPE:
            value = getDeviceSubtype(value);
            pyramid.deviceTypes.add(value);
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
            processExposureTime(value, pyramid, tagPrefix);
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
            processValueTag(value, pyramid, tagPrefix);
            break;
    }
}

private void processExposureTime(String value, Pyramid pyramid, String tagPrefix) {
    if (tagPrefix.length() == 0) {
        pyramid.exposureTimes.add(Long.parseLong(value));
    } else {
        pyramid.defaultExposureTime = Long.parseLong(value);
        pyramid.otherExposureTimes.add(pyramid.defaultExposureTime);
    }
}

private void processValueTag(String value, Pyramid pyramid, String tagPrefix) {
    if (tagPrefix.equals("Channel Wavelength ")) {
        pyramid.channelWavelengths.add(DataTools.parseDouble(value));
    } else if (tagPrefix.startsWith("Objective Working Distance")) {
        pyramid.workingDistance = DataTools.parseDouble(value);
    } else if (tagPrefix.equals("Z start position")) {
        pyramid.zStart = DataTools.parseDouble(value);
    } else if (tagPrefix.equals("Z increment")) {
        pyramid.zIncrement = DataTools.parseDouble(value);
    } else if (tagPrefix.equals("Z value")) {
        pyramid.zValues.add(DataTools.parseDouble(value));
    } else if (tagPrefix.equals("Timestamp ")) {
        pyramid.tValues.add(DataTools.parseDouble(value));
    }
}

private String processSpecialTags(TagFieldData fieldData, String value) {
    if (fieldData.tag == DOCUMENT_TIME || fieldData.tag == CREATION_TIME) {
        value = DateTools.convertDate(Long.parseLong(value) * 1000, DateTools.UNIX);
    }

    if (fieldData.tag == HAS_EXTERNAL_FILE) {
        expectETS = Integer.parseInt(value) == 1;
    }
    
    return value;
}

private void processDimensionProperties(TagFieldData fieldData, String storedValue) {
    if (!inDimensionProperties) return;
    
    Pyramid p = pyramids.get(metadataIndex);
    if (fieldData.tag == Z_START && !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("Z", dimensionTag);
    } else if ((fieldData.tag == TIME_START || fieldData.tag == DIMENSION_VALUE_ID) &&
               !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("T", dimensionTag);
    } else if (fieldData.tag == LAMBDA_START &&
               !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("L", dimensionTag);
    } else if (fieldData.tag == CHANNEL_PROPERTIES && foundChannelTag &&
               !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("C", dimensionTag);
    } else if (fieldData.tag == CHANNEL_PROPERTIES) {
        foundChannelTag = true;
    } else if (fieldData.tag == DIMENSION_MEANING && storedValue != null) {
        processDimensionMeaning(storedValue, p);
    }
}

private void processDimensionMeaning(String storedValue, Pyramid p) {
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
        default:
            // Note: This will never execute due to the throw statement
            throw new RuntimeException("Invalid dimension: " + dimension);
    }
}

private boolean shouldReturnEarly(TagFieldData fieldData, long headerFp, RandomAccessInputStream vsi) throws IOException {
    return (fieldData.nextField == 0 || fieldData.tag == -494804095) &&
           headerFp + fieldData.dataSize + 32 < vsi.length() && headerFp + fieldData.dataSize >= 0;
}

private boolean shouldBreakLoop(TagFieldData fieldData, long headerFp, RandomAccessInputStream vsi) throws IOException {
    return !(headerFp + fieldData.nextField < vsi.length() && headerFp + fieldData.nextField >= 0);
}

// Helper classes to reduce parameter passing
private static class TagContainerHeader {
    final long fp;
    final int headerSize;
    final int version;
    final int volumeVersion;
    final long dataFieldOffset;
    final int flags;

    TagContainerHeader(long fp, int headerSize, int version, int volumeVersion, 
                      long dataFieldOffset, int flags) {
        this.fp = fp;
        this.headerSize = headerSize;
        this.version = version;
        this.volumeVersion = volumeVersion;
        this.dataFieldOffset = dataFieldOffset;
        this.flags = flags;
    }
}

private static class TagFieldData {
    final int fieldType;
    final int tag;
    final long nextField;
    final int dataSize;
    final int realType;
    final boolean extraTag;
    final boolean extendedField;
    final boolean inlineData;
    final boolean array;
    final boolean newVolume;
    final int secondTag;

    TagFieldData(int fieldType, int tag, long nextField, int dataSize, int realType,
                boolean extraTag, boolean extendedField, boolean inlineData, 
                boolean array, boolean newVolume, int secondTag) {
        this.fieldType = fieldType;
        this.tag = tag;
        this.nextField = nextField;
        this.dataSize = dataSize;
        this.realType = realType;
        this.extraTag = extraTag;
        this.extendedField = extendedField;
        this.inlineData = inlineData;
        this.array = array;
        this.newVolume = newVolume;
        this.secondTag = secondTag;
    }
}