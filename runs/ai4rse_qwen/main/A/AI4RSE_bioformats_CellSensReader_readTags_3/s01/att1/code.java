private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
    try {
        TagContainerHeader header = readHeader(vsi);
        if (header == null) return;

        int tagCount = extractTagCount(header.flags);
        if (!isValidTagCount(vsi, tagCount)) return;

        seekToDataField(vsi, header.dataFieldOffset);
        processTags(vsi, populateMetadata, tagPrefix, tagCount);
        
    } catch (Exception e) {
        LOGGER.debug("Failed to read all tags", e);
    }
}

private TagContainerHeader readHeader(RandomAccessInputStream vsi) throws IOException {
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
    return new TagContainerHeader(headerSize, version, volumeVersion, dataFieldOffset, flags);
}

private void logHeaderInfo(int headerSize, int version, int volumeVersion, 
                          long dataFieldOffset, int flags) {
    LOGGER.debug("  headerSize = {}", headerSize);
    LOGGER.debug("  version = {}", version);
    LOGGER.debug("  volumeVersion = {}", volumeVersion);
    LOGGER.debug("  dataFieldOffset = {}", dataFieldOffset);
    LOGGER.debug("  flags = {}", flags);
}

private int extractTagCount(int flags) {
    return flags & 0xfffffff;
}

private boolean isValidTagCount(RandomAccessInputStream vsi, int tagCount) throws IOException {
    return tagCount <= vsi.length();
}

private void seekToDataField(RandomAccessInputStream vsi, long dataFieldOffset) throws IOException {
    long fp = vsi.getFilePointer();
    if (fp + dataFieldOffset < 0) {
        return;
    }
    
    vsi.seek(fp + dataFieldOffset);
}

private void processTags(RandomAccessInputStream vsi, boolean populateMetadata, 
                         String tagPrefix, int tagCount) throws IOException {
    LOGGER.debug("parsing {} tags from {}", tagCount, vsi.getFilePointer());
    
    for (int i = 0; i < tagCount; i++) {
        if (!hasEnoughBytesForTag(vsi)) {
            break;
        }
        
        TagField field = readTagField(vsi);
        processTagField(vsi, field, populateMetadata, tagPrefix);
        
        if (shouldStopProcessing(field.nextField)) {
            handleEndOfProcessing(vsi, field.dataSize);
            return;
        }
        
        if (!seekToNextField(vsi, field.nextField)) {
            break;
        }
    }
}

private boolean hasEnoughBytesForTag(RandomAccessInputStream vsi) throws IOException {
    return vsi.getFilePointer() + 16 < vsi.length();
}

private TagField readTagField(RandomAccessInputStream vsi) throws IOException {
    int fieldType = vsi.readInt();
    int tag = vsi.readInt();
    long nextField = vsi.readInt() & 0xffffffffL;
    int dataSize = vsi.readInt();
    
    LOGGER.debug("  tag #{}: fieldType={}, tag={}, nextField={}, dataSize={}",
        new Object[]{i, fieldType, tag, nextField, dataSize});
    
    TagFlags flags = new TagFlags(fieldType);
    int realType = fieldType & 0xffffff;
    int secondTag = -1;
    
    if (flags.extraTag) {
        secondTag = vsi.readInt();
    }
    
    logTagFlags(flags, realType);
    return new TagField(fieldType, tag, nextField, dataSize, flags, realType, secondTag);
}

private void logTagFlags(TagFlags flags, int realType) {
    LOGGER.debug("  inlineData = {}", flags.inlineData);
    LOGGER.debug("  extraTag = {}", flags.extraTag);
    LOGGER.debug("  extendedField = {}", flags.extendedField);
    LOGGER.debug("  realType = {}", realType);
}

private void processTagField(RandomAccessInputStream vsi, TagField field, 
                            boolean populateMetadata, String tagPrefix) throws IOException {
    updateMetadataIndex(field.tag);
    
    ensurePyramidCapacity();
    
    if (field.flags.extendedField && field.realType == NEW_VOLUME_HEADER) {
        processExtendedVolumeHeader(vsi, field, tagPrefix);
    } else if (field.flags.extendedField && isPropertySetVolume(field.realType)) {
        processPropertySetVolume(vsi, field, tagPrefix);
    } else {
        processRegularTag(vsi, field, populateMetadata, tagPrefix);
    }
}

private void updateMetadataIndex(int tag) {
    if (tag == EXTERNAL_FILE_PROPERTIES && previousTag == IMAGE_FRAME_VOLUME) {
        metadataIndex++;
    } else if (tag == DOCUMENT_PROPERTIES || tag == SLIDE_PROPERTIES) {
        metadataIndex = -1;
    }
    previousTag = tag;
}

private void ensurePyramidCapacity() {
    while (metadataIndex >= pyramids.size()) {
        pyramids.add(new Pyramid());
    }
}

private boolean isPropertySetVolume(int realType) {
    return realType == PROPERTY_SET_VOLUME || realType == NEW_MDIM_VOLUME_HEADER;
}

private void processExtendedVolumeHeader(RandomAccessInputStream vsi, TagField field, 
                                        String tagPrefix) throws IOException {
    handleDimensionProperties(field.tag);
    
    long endPointer = vsi.getFilePointer() + field.dataSize;
    while (vsi.getFilePointer() < endPointer && vsi.getFilePointer() < vsi.length()) {
        long start = vsi.getFilePointer();
        readTags(vsi, populateMetadata || inDimensionProperties, getVolumeName(field.tag));
        long end = vsi.getFilePointer();
        if (start >= end) {
            break;
        }
    }
    
    resetDimensionProperties(field.tag);
}

private void handleDimensionProperties(int tag) {
    if (tag == DIMENSION_DESCRIPTION_VOLUME) {
        dimensionTag = secondTag;
        inDimensionProperties = true;
    }
}

private void resetDimensionProperties(int tag) {
    if (tag == DIMENSION_DESCRIPTION_VOLUME) {
        inDimensionProperties = false;
        foundChannelTag = false;
    }
}

private void processPropertySetVolume(RandomAccessInputStream vsi, TagField field, 
                                     String tagPrefix) throws IOException {
    long start = vsi.getFilePointer();
    String tagName = field.realType == NEW_MDIM_VOLUME_HEADER ? getVolumeName(field.tag) : tagPrefix;
    tagName = adjustTagName(tagName, field.tag);
    readTags(vsi, field.tag != 2037, tagName);
}

private String adjustTagName(String tagName, int tag) {
    if (tagName.isEmpty() && realType == NEW_MDIM_VOLUME_HEADER) {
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
    return tagName;
}

private void processRegularTag(RandomAccessInputStream vsi, TagField field, 
                               boolean populateMetadata, String tagPrefix) throws IOException {
    String tagName = getTagName(field.tag);
    String value = field.flags.inlineData ? String.valueOf(field.dataSize) : " ";
    
    Pyramid pyramid = getPyramid();
    value = readFieldValue(vsi, field, pyramid);
    
    processSpecialTags(field, value, pyramid);
    value = formatDateTimeValue(field, value);
    handleExternalFileTag(field, value);
    
    if (tagName != null && populateMetadata) {
        storeMetadata(tagPrefix, tagName, value, field);
    }
    
    String storedValue = value;
    processDimensionOrdering(field, storedValue);
}

private Pyramid getPyramid() {
    return metadataIndex < 0 ? null : pyramids.get(metadataIndex);
}

private String readFieldValue(RandomAccessInputStream vsi, TagField field, Pyramid pyramid) 
        throws IOException {
    if (field.flags.inlineData || field.dataSize <= 0) {
        return field.flags.inlineData ? String.valueOf(field.dataSize) : " ";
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
            return Boolean.valueOf(vsi.readBoolean()).toString();
        case TCHAR:
        case UNICODE_TCHAR:
            return readStringValue(vsi, field.dataSize, pyramid);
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
            return readIntegerArray(vsi, field.dataSize, pyramid, field.tag);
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
            return readDoubleArray(vsi, field.dataSize, pyramid, field.tag);
        case RGB:
        case BGR:
            return readRGBValue(vsi, field.realType);
        default:
            skipUnknownType(vsi, field.dataSize);
            return " ";
    }
}

private String readStringValue(RandomAccessInputStream vsi, int dataSize, Pyramid pyramid) 
        throws IOException {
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

private String readIntegerArray(RandomAccessInputStream vsi, int dataSize, 
                               Pyramid pyramid, int tag) throws IOException {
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
    
    processImageBoundaryTag(tag, intValues, pyramid);
    processTileOriginTag(tag, intValues, pyramid);
    
    return sb.toString();
}

private void processImageBoundaryTag(int tag, int[] intValues, Pyramid pyramid) {
    if (tag == IMAGE_BOUNDARY) {
        if (pyramid != null && pyramid.width == null) {
            pyramid.width = intValues[2];
            pyramid.height = intValues[3];
        }
    }
}

private void processTileOriginTag(int tag, int[] intValues, Pyramid pyramid) {
    if (tag == TILE_ORIGIN) {
        if (pyramid != null) {
            pyramid.tileOriginX = intValues[0];
            pyramid.tileOriginY = intValues[1];
        }
    }
}

private String readDoubleArray(RandomAccessInputStream vsi, int dataSize, 
                              Pyramid pyramid, int tag) throws IOException {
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
    
    processFrameScaleTag(tag, doubleValues, pyramid);
    processFrameOriginTag(tag, doubleValues, pyramid);
    processCalibrationFunction(tag, doubleValues);
    
    return sb.toString();
}

private void processFrameScaleTag(int tag, double[] doubleValues, Pyramid pyramid) {
    if (tag == RWC_FRAME_SCALE) {
        if (pyramid != null && pyramid.physicalSizeX == null) {
            pyramid.physicalSizeX = doubleValues[0];
            pyramid.physicalSizeY = doubleValues[1];
        }
    }
}

private void processFrameOriginTag(int tag, double[] doubleValues, Pyramid pyramid) {
    if (tag == RWC_FRAME_ORIGIN) {
        if (pyramid != null && pyramid.originX == null) {
            pyramid.originX = doubleValues[0];
            pyramid.originY = doubleValues[1];
        }
    }
}

private void processCalibrationFunction(int tag, double[] doubleValues) {
    if (tag == VALUE && "Calibration Function ".equals(tagPrefix) && 
        realType == DOUBLE_2 && doubleValues.length >= 4 && 
        (doubleValues.length % 2) == 0) {
        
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
}

private String readRGBValue(RandomAccessInputStream vsi, int realType) throws IOException {
    if (realType == RGB) {
        int red = vsi.read();
        int green = vsi.read();
        int blue = vsi.read();
        return "red = " + red + ", green = " + green + ", blue = " + blue;
    } else { // BGR
        int blue = vsi.read();
        int green = vsi.read();
        int red = vsi.read();
        return "red = " + red + ", green = " + green + ", blue = " + blue;
    }
}

private void skipUnknownType(RandomAccessInputStream vsi, int dataSize) throws IOException {
    vsi.skipBytes(dataSize);
}

private void processSpecialTags(TagField field, String value, Pyramid pyramid) {
    if (metadataIndex >= 0) {
        try {
            processPyramidSpecificTags(field, value, pyramid);
        } catch (NumberFormatException e) {
            LOGGER.debug("Could not parse tag " + field.tag, e);
        }
    }
}

private void processPyramidSpecificTags(TagField field, String value, Pyramid pyramid) {
    switch (field.tag) {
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
            processExposureTime(field, value, pyramid);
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
            processValueTag(field, value, pyramid);
            break;
    }
}

private void processExposureTime(TagField field, String value, Pyramid pyramid) {
    if (tagPrefix.length() == 0) {
        pyramid.exposureTimes.add(Long.parseLong(value));
    } else {
        pyramid.defaultExposureTime = Long.parseLong(value);
        pyramid.otherExposureTimes.add(pyramid.defaultExposureTime);
    }
}

private void processValueTag(TagField field, String value, Pyramid pyramid) {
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

private String formatDateTimeValue(TagField field, String value) {
    if (field.tag == DOCUMENT_TIME || field.tag == CREATION_TIME) {
        return DateTools.convertDate(Long.parseLong(value) * 1000, DateTools.UNIX);
    }
    return value;
}

private void handleExternalFileTag(TagField field, String value) {
    if (field.tag == HAS_EXTERNAL_FILE) {
        expectETS = Integer.parseInt(value) == 1;
    }
}

private void storeMetadata(String tagPrefix, String tagName, String value, TagField field) {
    if (metadataIndex >= 0) {
        addMetaList(tagPrefix + tagName, value, pyramids.get(metadataIndex).originalMetadata);
    } else if (field.tag != VALUE || tagPrefix.length() > 0) {
        addGlobalMetaList(tagPrefix + tagName, value);
    }
    
    updateCounters(tagPrefix, tagName);
}

private void updateCounters(String tagPrefix, String tagName) {
    if ("Channel Wavelength Value".equals(tagPrefix + tagName)) {
        channelCount++;
    } else if ("Z valueValue".equals(tagPrefix + tagName)) {
        zCount++;
    }
}

private void processDimensionOrdering(TagField field, String storedValue) {
    if (!inDimensionProperties) return;
    
    Pyramid p = pyramids.get(metadataIndex);
    processDimensionMapping(field, storedValue, p);
}

private void processDimensionMapping(TagField field, String storedValue, Pyramid p) {
    if (field.tag == Z_START && !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("Z", dimensionTag);
    } else if ((field.tag == TIME_START || field.tag == DIMENSION_VALUE_ID) &&
               !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("T", dimensionTag);
    } else if (field.tag == LAMBDA_START && !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("L", dimensionTag);
    } else if (field.tag == CHANNEL_PROPERTIES && foundChannelTag &&
               !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("C", dimensionTag);
    } else if (field.tag == CHANNEL_PROPERTIES) {
        foundChannelTag = true;
    } else if (field.tag == DIMENSION_MEANING && storedValue != null) {
        processMeaningTag(storedValue, p);
    }
}

private void processMeaningTag(String storedValue, Pyramid p) {
    try {
        int dimension = Integer.parseInt(storedValue);
        mapDimensionToAxis(dimension, p);
    } catch (NumberFormatException e) {
        // Handle parsing error silently
    }
}

private void mapDimensionToAxis(int dimension, Pyramid p) throws FormatException {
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
            throw new FormatException("Invalid dimension: " + dimension);
    }
}

private boolean shouldStopProcessing(long nextField) {
    return nextField == 0 || tag == -494804095;
}

private void handleEndOfProcessing(RandomAccessInputStream vsi, int dataSize) throws IOException {
    long fp = vsi.getFilePointer();
    if (fp + dataSize + 32 < vsi.length() && fp + dataSize >= 0) {
        vsi.seek(fp + dataSize + 32);
    }
}

private boolean seekToNextField(RandomAccessInputStream vsi, long nextField) throws IOException {
    long fp = vsi.getFilePointer();
    if (fp + nextField < vsi.length() && fp + nextField >= 0) {
        vsi.seek(fp + nextField);
        return true;
    }
    return false;
}

// Helper classes to encapsulate data
private static class TagContainerHeader {
    final int headerSize;
    final int version;
    final int volumeVersion;
    final long dataFieldOffset;
    final int flags;
    
    TagContainerHeader(int headerSize, int version, int volumeVersion, 
                      long dataFieldOffset, int flags) {
        this.headerSize = headerSize;
        this.version = version;
        this.volumeVersion = volumeVersion;
        this.dataFieldOffset = dataFieldOffset;
        this.flags = flags;
    }
}

private static class TagFlags {
    final boolean extraTag;
    final boolean extendedField;
    final boolean inlineData;
    final boolean array;
    final boolean newVolume;
    
    TagFlags(int fieldType) {
        extraTag = ((fieldType & 0x8000000) >> 27) == 1;
        extendedField = ((fieldType & 0x10000000) >> 28) == 1;
        inlineData = ((fieldType & 0x40000000) >> 30) == 1;
        array = (!inlineData && !extendedField) && ((fieldType & 0x20000000) >> 29) == 1;
        newVolume = ((fieldType & 0x80000000) >> 31) == 1;
    }
}

private static class TagField {
    final int fieldType;
    final int tag;
    final long nextField;
    final int dataSize;
    final TagFlags flags;
    final int realType;
    final int secondTag;
    
    TagField(int fieldType, int tag, long nextField, int dataSize, 
             TagFlags flags, int realType, int secondTag) {
        this.fieldType = fieldType;
        this.tag = tag;
        this.nextField = nextField;
        this.dataSize = dataSize;
        this.flags = flags;
        this.realType = realType;
        this.secondTag = secondTag;
    }
}