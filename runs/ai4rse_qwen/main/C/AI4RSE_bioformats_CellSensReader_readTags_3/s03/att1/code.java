private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
    try {
        TagContainerHeader header = readTagContainerHeader(vsi);
        if (header == null) return;

        int tagCount = header.flags & 0xfffffff;
        if (isInvalidTagCount(tagCount, vsi)) return;

        vsi.seek(header.startPosition + header.dataFieldOffset);
        if (isInvalidFilePointer(vsi)) return;

        processTags(vsi, populateMetadata, tagPrefix, tagCount, header.startPosition);
    } catch (Exception e) {
        LOGGER.debug("Failed to read all tags", e);
    }
}

private TagContainerHeader readTagContainerHeader(RandomAccessInputStream vsi) throws IOException {
    long startPosition = vsi.getFilePointer();
    if (startPosition + 24 >= vsi.length()) {
        return null;
    }
    
    LOGGER.debug("reading tag container data from {}", startPosition);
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
    
    return new TagContainerHeader(startPosition, headerSize, version, volumeVersion, 
                                  dataFieldOffset, flags);
}

private boolean isInvalidTagCount(int tagCount, RandomAccessInputStream vsi) {
    return tagCount > vsi.length();
}

private boolean isInvalidFilePointer(RandomAccessInputStream vsi) throws IOException {
    return vsi.getFilePointer() >= vsi.length();
}

private void processTags(RandomAccessInputStream vsi, boolean populateMetadata, 
                         String tagPrefix, int tagCount, long startPosition) throws IOException {
    for (int i = 0; i < tagCount; i++) {
        if (shouldBreakProcessing(vsi)) break;
        
        TagDataField field = readDataField(vsi, i);
        if (field == null) return;
        
        updateMetadataIndex(field.tag);
        
        if (field.extendedField && isVolumeHeaderType(field.realType)) {
            processExtendedVolumeHeader(vsi, populateMetadata, tagPrefix, field, startPosition);
        } else if (field.extendedField && isPropertySetVolume(field.realType)) {
            processPropertySetVolume(vsi, tagPrefix, field);
        } else {
            processRegularTag(vsi, populateMetadata, tagPrefix, field, startPosition);
        }
        
        if (shouldReturnEarly(field.nextField, startPosition, vsi)) {
            return;
        }
        
        if (shouldSeekToNextField(startPosition, field.nextField, vsi)) {
            vsi.seek(startPosition + field.nextField);
        } else {
            break;
        }
    }
}

private boolean shouldBreakProcessing(RandomAccessInputStream vsi) throws IOException {
    return vsi.getFilePointer() + 16 >= vsi.length();
}

private TagDataField readDataField(RandomAccessInputStream vsi, int index) throws IOException {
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
    
    return new TagDataField(fieldType, tag, nextField, dataSize, realType, 
                           extraTag, extendedField, inlineData, array, newVolume, secondTag);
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

private boolean isVolumeHeaderType(int realType) {
    return realType == NEW_VOLUME_HEADER;
}

private boolean isPropertySetVolume(int realType) {
    return realType == PROPERTY_SET_VOLUME || realType == NEW_MDIM_VOLUME_HEADER;
}

private void processExtendedVolumeHeader(RandomAccessInputStream vsi, boolean populateMetadata,
                                        String tagPrefix, TagDataField field, 
                                        long startPosition) throws IOException {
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

private void processPropertySetVolume(RandomAccessInputStream vsi, String tagPrefix, 
                                      TagDataField field) throws IOException {
    long start = vsi.getFilePointer();
    String tagName = field.realType == NEW_MDIM_VOLUME_HEADER ? getVolumeName(field.tag) : tagPrefix;
    
    if (tagName.isEmpty() && field.realType == NEW_MDIM_VOLUME_HEADER) {
        tagName = getTagNameForEmptyHeader(field.tag);
    }
    
    readTags(vsi, field.tag != 2037, tagName);
}

private String getTagNameForEmptyHeader(int tag) {
    switch (tag) {
        case Z_START: return "Z start position";
        case Z_INCREMENT: return "Z increment";
        case Z_VALUE: return "Z value";
        default: return "";
    }
}

private void processRegularTag(RandomAccessInputStream vsi, boolean populateMetadata,
                               String tagPrefix, TagDataField field, long startPosition) 
                               throws IOException {
    String tagName = getTagName(field.tag);
    String value = field.inlineData ? String.valueOf(field.dataSize) : " ";
    
    Pyramid pyramid = metadataIndex < 0 ? null : pyramids.get(metadataIndex);
    
    if (!field.inlineData && field.dataSize > 0) {
        value = readTagValue(vsi, field.realType, field.dataSize, field.tag, pyramid);
    }
    
    processPyramidMetadata(field.tag, tagPrefix, value, pyramid);
    
    if (field.tag == DOCUMENT_TIME || field.tag == CREATION_TIME) {
        value = DateTools.convertDate(Long.parseLong(value) * 1000, DateTools.UNIX);
    }
    
    if (field.tag == HAS_EXTERNAL_FILE) {
        expectETS = Integer.parseInt(value) == 1;
    }
    
    if (tagName != null && populateMetadata) {
        storeMetadata(tagPrefix, tagName, value, pyramid);
        updateCounts(tagPrefix, tagName);
    }
    
    processDimensionProperties(field.tag, value);
}

private String readTagValue(RandomAccessInputStream vsi, int realType, int dataSize, 
                           int tag, Pyramid pyramid) throws IOException {
    switch (realType) {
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
            return readStringTagValue(vsi, dataSize, tag, pyramid);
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
            return readIntegerArrayTagValue(vsi, dataSize, tag, pyramid);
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
            return readDoubleArrayTagValue(vsi, dataSize, tag, tagPrefix, realType);
        case RGB:
            return readRGBTagValue(vsi);
        case BGR:
            return readBGRTagValue(vsi);
        default:
            return " ";
    }
}

private String readStringTagValue(RandomAccessInputStream vsi, int dataSize, int tag, 
                                 Pyramid pyramid) throws IOException {
    String value = vsi.readString(dataSize);
    value = DataTools.stripString(value);
    
    if (tag == CHANNEL_NAME) {
        if (pyramid != null) {
            pyramid.channelNames.add(value);
        }
    } else if (tag == STACK_NAME && !value.equals("0")) {
        if (pyramid != null && pyramid.name == null) {
            pyramid.name = value;
        }
    }
    
    return value;
}

private String readIntegerArrayTagValue(RandomAccessInputStream vsi, int dataSize, 
                                       int tag, Pyramid pyramid) throws IOException {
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
    
    updatePyramidWithIntegerValues(tag, intValues, pyramid);
    return sb.toString();
}

private void updatePyramidWithIntegerValues(int tag, int[] intValues, Pyramid pyramid) {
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

private String readDoubleArrayTagValue(RandomAccessInputStream vsi, int dataSize, 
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
    
    processCalibrationFunction(tag, tagPrefix, realType, nDoubleValues, doubleValues);
    return sb.toString();
}

private void processCalibrationFunction(int tag, String tagPrefix, int realType, 
                                       int nDoubleValues, double[] doubleValues) {
    if (tag == VALUE && "Calibration Function ".equals(tagPrefix) && realType == DOUBLE_2
        && nDoubleValues >= 4 && (nDoubleValues % 2) == 0) {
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

private void processPyramidMetadata(int tag, String tagPrefix, String value, Pyramid pyramid) {
    if (metadataIndex >= 0) {
        try {
            processSpecificTagMetadata(tag, value, pyramid);
        } catch (NumberFormatException e) {
            LOGGER.debug("Could not parse tag " + tag, e);
        }
    }
}

private void processSpecificTagMetadata(int tag, String value, Pyramid pyramid) {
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
            processExposureTime(tagPrefix, value, pyramid);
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
            processValueTag(value);
            break;
    }
}

private void processExposureTime(String tagPrefix, String value, Pyramid pyramid) {
    if (tagPrefix.length() == 0) {
        pyramid.exposureTimes.add(Long.parseLong(value));
    } else {
        pyramid.defaultExposureTime = Long.parseLong(value);
        pyramid.otherExposureTimes.add(pyramid.defaultExposureTime);
    }
}

private void processValueTag(String value) {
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

private void storeMetadata(String tagPrefix, String tagName, String value, Pyramid pyramid) {
    if (metadataIndex >= 0) {
        addMetaList(tagPrefix + tagName, value, pyramids.get(metadataIndex).originalMetadata);
    } else if (tag != VALUE || tagPrefix.length() > 0) {
        addGlobalMetaList(tagPrefix + tagName, value);
    }
}

private void updateCounts(String tagPrefix, String tagName) {
    if ("Channel Wavelength Value".equals(tagPrefix + tagName)) {
        channelCount++;
    } else if ("Z valueValue".equals(tagPrefix + tagName)) {
        zCount++;
    }
}

private void processDimensionProperties(int tag, String storedValue) {
    if (!inDimensionProperties) return;
    
    Pyramid p = pyramids.get(metadataIndex);
    if (tag == Z_START && !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("Z", dimensionTag);
    } else if ((tag == TIME_START || tag == DIMENSION_VALUE_ID) &&
               !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("T", dimensionTag);
    } else if (tag == LAMBDA_START &&
               !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("L", dimensionTag);
    } else if (tag == CHANNEL_PROPERTIES && foundChannelTag &&
               !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("C", dimensionTag);
    } else if (tag == CHANNEL_PROPERTIES) {
        foundChannelTag = true;
    } else if (tag == DIMENSION_MEANING && storedValue != null) {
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
            throw new FormatException("Invalid dimension: " + dimension);
    }
}

private boolean shouldReturnEarly(long nextField, long startPosition, RandomAccessInputStream vsi) 
                                 throws IOException {
    return nextField == 0 || tag == -494804095 ||
           (startPosition + dataSize + 32 < vsi.length() && startPosition + dataSize >= 0);
}

private boolean shouldSeekToNextField(long startPosition, long nextField, 
                                     RandomAccessInputStream vsi) throws IOException {
    return startPosition + nextField < vsi.length() && startPosition + nextField >= 0;
}

// Helper classes for cleaner structure
private static class TagContainerHeader {
    final long startPosition;
    final int headerSize;
    final int version;
    final int volumeVersion;
    final long dataFieldOffset;
    final int flags;
    
    TagContainerHeader(long startPosition, int headerSize, int version, 
                      int volumeVersion, long dataFieldOffset, int flags) {
        this.startPosition = startPosition;
        this.headerSize = headerSize;
        this.version = version;
        this.volumeVersion = volumeVersion;
        this.dataFieldOffset = dataFieldOffset;
        this.flags = flags;
    }
}

private static class TagDataField {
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
    
    TagDataField(int fieldType, int tag, long nextField, int dataSize, int realType,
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