private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
    try {
        TagContainerHeader header = readTagContainerHeader(vsi);
        if (header == null) return;

        int tagCount = header.flags & 0xfffffff;
        if (shouldSkipTagProcessing(header, tagCount)) return;

        vsi.seek(header.fp + header.dataFieldOffset);
        if (vsi.getFilePointer() >= vsi.length()) return;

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
    
    LOGGER.debug("reading tag container data from {}", fp);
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

private boolean shouldSkipTagProcessing(TagContainerHeader header, int tagCount) {
    return header.fp + header.dataFieldOffset < 0 || tagCount > vsi.length();
}

private void processTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix, 
                        int tagCount, long fp) throws IOException {
    for (int i = 0; i < tagCount; i++) {
        if (vsi.getFilePointer() + 16 >= vsi.length()) {
            break;
        }

        TagDataField field = readDataField(vsi, i);
        if (field.tag < 0) {
            handleNegativeTag(vsi, field.dataSize);
            return;
        }

        updateMetadataIndex(field.tag);
        ensurePyramidCapacity();

        boolean processed = processExtendedFields(vsi, populateMetadata, tagPrefix, field, fp);
        if (!processed) {
            processStandardField(vsi, populateMetadata, tagPrefix, field, fp);
        }

        if (inDimensionProperties) {
            updateDimensionOrdering(field.tag, field.storedValue);
        }

        if (shouldBreakProcessing(field.nextField, field.tag, fp, vsi.length())) {
            break;
        }
        
        vsi.seek(fp + field.nextField);
    }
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
    
    logFieldFlags(inlineData, extraTag, extendedField, realType);
    
    return new TagDataField(fieldType, tag, nextField, dataSize, realType, extraTag, 
                           extendedField, inlineData, array, newVolume, secondTag);
}

private void logFieldFlags(boolean inlineData, boolean extraTag, boolean extendedField, int realType) {
    LOGGER.debug("  inlineData = {}", inlineData);
    LOGGER.debug("  extraTag = {}", extraTag);
    LOGGER.debug("  extendedField = {}", extendedField);
    LOGGER.debug("  realType = {}", realType);
}

private void handleNegativeTag(RandomAccessInputStream vsi, int dataSize) throws IOException {
    if (dataSize + vsi.getFilePointer() < vsi.length()) {
        vsi.skipBytes(dataSize);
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

private boolean processExtendedFields(RandomAccessInputStream vsi, boolean populateMetadata, 
                                     String tagPrefix, TagDataField field, long fp) throws IOException {
    if (!field.extendedField) return false;
    
    if (field.realType == NEW_VOLUME_HEADER) {
        return processNewVolumeHeader(vsi, populateMetadata, tagPrefix, field, fp);
    } else if (field.realType == PROPERTY_SET_VOLUME || field.realType == NEW_MDIM_VOLUME_HEADER) {
        return processPropertySetVolume(vsi, populateMetadata, tagPrefix, field);
    }
    
    return false;
}

private boolean processNewVolumeHeader(RandomAccessInputStream vsi, boolean populateMetadata, 
                                      String tagPrefix, TagDataField field, long fp) throws IOException {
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
    
    return true;
}

private boolean processPropertySetVolume(RandomAccessInputStream vsi, boolean populateMetadata, 
                                        String tagPrefix, TagDataField field) throws IOException {
    long start = vsi.getFilePointer();
    String tagName = field.realType == NEW_MDIM_VOLUME_HEADER ? getVolumeName(field.tag) : tagPrefix;
    
    if (tagName.isEmpty() && field.realType == NEW_MDIM_VOLUME_HEADER) {
        tagName = getZTagName(field.tag);
    }
    
    readTags(vsi, field.tag != 2037, tagName);
    return true;
}

private String getZTagName(int tag) {
    switch (tag) {
        case Z_START: return "Z start position";
        case Z_INCREMENT: return "Z increment";
        case Z_VALUE: return "Z value";
        default: return "";
    }
}

private void processStandardField(RandomAccessInputStream vsi, boolean populateMetadata, 
                                  String tagPrefix, TagDataField field, long fp) throws IOException {
    String tagName = getTagName(field.tag);
    String value = field.inlineData ? String.valueOf(field.dataSize) : " ";
    Pyramid pyramid = metadataIndex < 0 ? null : pyramids.get(metadataIndex);

    if (!field.inlineData && field.dataSize > 0) {
        value = readFieldValue(vsi, field, pyramid);
    }

    if (metadataIndex >= 0) {
        updatePyramidFromTag(field.tag, value, pyramid, tagPrefix);
    }

    value = formatSpecialTags(field.tag, value);

    if (field.tag == HAS_EXTERNAL_FILE) {
        expectETS = Integer.parseInt(value) == 1;
    }

    if (tagName != null && populateMetadata) {
        storeMetadata(tagPrefix, tagName, value, pyramid);
        updateCounters(tagPrefix, tagName);
    }
    
    field.storedValue = value;
}

private String readFieldValue(RandomAccessInputStream vsi, TagDataField field, Pyramid pyramid) 
        throws IOException {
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
            return readStringValue(vsi, field.dataSize, field.tag, pyramid);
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
            return readIntegerArrayValue(vsi, field.dataSize, field.tag, pyramid);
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
            return readDoubleArrayValue(vsi, field.dataSize, field.tag, field.realType, tagPrefix, pyramid);
        case RGB:
            return readRGBValue(vsi);
        case BGR:
            return readBGRValue(vsi);
        default:
            return " ";
    }
}

private String readStringValue(RandomAccessInputStream vsi, int dataSize, int tag, Pyramid pyramid) 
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

private String readIntegerArrayValue(RandomAccessInputStream vsi, int dataSize, int tag, Pyramid pyramid) 
        throws IOException {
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
    
    updatePyramidFromIntArray(tag, intValues, pyramid);
    return sb.toString();
}

private void updatePyramidFromIntArray(int tag, int[] intValues, Pyramid pyramid) {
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

private String readDoubleArrayValue(RandomAccessInputStream vsi, int dataSize, int tag, 
                                   int realType, String tagPrefix, Pyramid pyramid) throws IOException {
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
    
    updatePyramidFromDoubleArray(tag, realType, tagPrefix, doubleValues, pyramid);
    processCalibrationFunction(tag, realType, tagPrefix, nDoubleValues, doubleValues);
    
    return sb.toString();
}

private void updatePyramidFromDoubleArray(int tag, int realType, String tagPrefix, 
                                         double[] doubleValues, Pyramid pyramid) {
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
    }
}

private void processCalibrationFunction(int tag, int realType, String tagPrefix, 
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

private void updatePyramidFromTag(int tag, String value, Pyramid pyramid, String tagPrefix) {
    try {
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
                handleExposureTime(value, pyramid, tagPrefix);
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
                handleValueTag(value, pyramid, tagPrefix);
                break;
        }
    } catch (NumberFormatException e) {
        LOGGER.debug("Could not parse tag " + tag, e);
    }
}

private void handleExposureTime(String value, Pyramid pyramid, String tagPrefix) {
    if (tagPrefix.length() == 0) {
        pyramid.exposureTimes.add(Long.parseLong(value));
    } else {
        pyramid.defaultExposureTime = Long.parseLong(value);
        pyramid.otherExposureTimes.add(pyramid.defaultExposureTime);
    }
}

private void handleValueTag(String value, Pyramid pyramid, String tagPrefix) {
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

private String formatSpecialTags(int tag, String value) {
    if (tag == DOCUMENT_TIME || tag == CREATION_TIME) {
        value = DateTools.convertDate(Long.parseLong(value) * 1000, DateTools.UNIX);
    }
    return value;
}

private void storeMetadata(String tagPrefix, String tagName, String value, Pyramid pyramid) {
    if (metadataIndex >= 0) {
        addMetaList(tagPrefix + tagName, value, pyramids.get(metadataIndex).originalMetadata);
    } else if (tagPrefix.length() > 0 || !"VALUE".equals(tagName)) {
        addGlobalMetaList(tagPrefix + tagName, value);
    }
}

private void updateCounters(String tagPrefix, String tagName) {
    String fullTagName = tagPrefix + tagName;
    if ("Channel Wavelength Value".equals(fullTagName)) {
        channelCount++;
    } else if ("Z valueValue".equals(fullTagName)) {
        zCount++;
    }
}

private void updateDimensionOrdering(int tag, String storedValue) {
    Pyramid p = pyramids.get(metadataIndex);
    
    if (tag == Z_START && !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("Z", dimensionTag);
    } else if ((tag == TIME_START || tag == DIMENSION_VALUE_ID) && !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("T", dimensionTag);
    } else if (tag == LAMBDA_START && !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("L", dimensionTag);
    } else if (tag == CHANNEL_PROPERTIES && foundChannelTag && !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("C", dimensionTag);
    } else if (tag == CHANNEL_PROPERTIES) {
        foundChannelTag = true;
    } else if (tag == DIMENSION_MEANING && storedValue != null) {
        processDimensionMeaning(storedValue, p);
    }
}

private void processDimensionMeaning(String storedValue, Pyramid p) {
    try {
        int dimension = Integer.parseInt(storedValue);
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
    } catch (NumberFormatException e) {
        // Ignore invalid number format
    }
}

private boolean shouldBreakProcessing(long nextField, int tag, long fp, long length) {
    return nextField == 0 || tag == -494804095 || fp + nextField >= length || fp + nextField < 0;
}

// Helper classes to encapsulate data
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
    String storedValue;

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
        this.storedValue = null;
    }
}