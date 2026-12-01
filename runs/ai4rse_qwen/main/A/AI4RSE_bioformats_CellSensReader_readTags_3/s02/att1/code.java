private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
    try {
        TagContainerHeader header = readTagContainerHeader(vsi);
        if (header == null) return;

        long fp = vsi.getFilePointer();
        vsi.seek(fp + header.dataFieldOffset);

        if (!isValidTagReadingPosition(vsi, header.tagCount)) return;

        processTags(vsi, populateMetadata, tagPrefix, header.tagCount, fp);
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

    int tagCount = flags & 0xfffffff;
    if (fp + dataFieldOffset < 0) {
        return null;
    }

    return new TagContainerHeader(headerSize, version, volumeVersion, dataFieldOffset, flags, tagCount);
}

private void logHeaderInfo(int headerSize, int version, int volumeVersion, long dataFieldOffset, int flags) {
    LOGGER.debug("  headerSize = {}", headerSize);
    LOGGER.debug("  version = {}", version);
    LOGGER.debug("  volumeVersion = {}", volumeVersion);
    LOGGER.debug("  dataFieldOffset = {}", dataFieldOffset);
    LOGGER.debug("  flags = {}", flags);
}

private boolean isValidTagReadingPosition(RandomAccessInputStream vsi, int tagCount) throws IOException {
    if (vsi.getFilePointer() >= vsi.length()) {
        return false;
    }
    if (tagCount > vsi.length()) {
        return false;
    }
    return true;
}

private void processTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix, 
                         int tagCount, long fp) throws IOException {
    for (int i = 0; i < tagCount; i++) {
        if (!isValidTagPosition(vsi)) break;

        TagFieldData fieldData = readTagFieldData(vsi, i);
        if (fieldData == null) continue;

        TagFlags flags = new TagFlags(fieldData.fieldType);
        String storedValue = null;

        if (fieldData.tag < 0) {
            handleNegativeTag(vsi, fieldData, flags.inlineData);
            return;
        }

        updateMetadataIndex(fieldData.tag);
        
        while (metadataIndex >= pyramids.size()) {
            pyramids.add(new Pyramid());
        }

        if (flags.extendedField && fieldData.realType == NEW_VOLUME_HEADER) {
            storedValue = processExtendedNewVolumeHeader(vsi, populateMetadata, tagPrefix, 
                                                        fieldData, flags, fp);
        } else if (flags.extendedField && isPropertySetVolume(fieldData.realType)) {
            processExtendedPropertySetVolume(vsi, tagPrefix, fieldData, flags);
        } else {
            storedValue = processStandardTag(vsi, populateMetadata, tagPrefix, fieldData, flags);
        }

        if (inDimensionProperties) {
            updateDimensionOrdering(fieldData.tag, storedValue);
        }

        if (!handleNextFieldNavigation(vsi, fieldData, fp)) {
            break;
        }
    }
}

private boolean isValidTagPosition(RandomAccessInputStream vsi) throws IOException {
    return vsi.getFilePointer() + 16 < vsi.length();
}

private TagFieldData readTagFieldData(RandomAccessInputStream vsi, int index) throws IOException {
    int fieldType = vsi.readInt();
    int tag = vsi.readInt();
    long nextField = vsi.readInt() & 0xffffffffL;
    int dataSize = vsi.readInt();
    
    int secondTag = -1;
    boolean extraTag = ((fieldType & 0x8000000) >> 27) == 1;
    if (extraTag) {
        secondTag = vsi.readInt();
    }
    
    int realType = fieldType & 0xffffff;
    
    LOGGER.debug("  tag #{}: fieldType={}, tag={}, nextField={}, dataSize={}",
        new Object[]{index, fieldType, tag, nextField, dataSize});
    LOGGER.debug("  inlineData = {}", ((fieldType & 0x40000000) >> 30) == 1);
    LOGGER.debug("  extraTag = {}", extraTag);
    LOGGER.debug("  extendedField = {}", ((fieldType & 0x10000000) >> 28) == 1);
    LOGGER.debug("  realType = {}", realType);

    return new TagFieldData(fieldType, tag, nextField, dataSize, realType, secondTag);
}

private void handleNegativeTag(RandomAccessInputStream vsi, TagFieldData fieldData, boolean inlineData) 
        throws IOException {
    if (!inlineData && fieldData.dataSize + vsi.getFilePointer() < vsi.length()) {
        vsi.skipBytes(fieldData.dataSize);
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

private String processExtendedNewVolumeHeader(RandomAccessInputStream vsi, boolean populateMetadata, 
                                             String tagPrefix, TagFieldData fieldData, TagFlags flags, 
                                             long fp) throws IOException {
    if (fieldData.tag == DIMENSION_DESCRIPTION_VOLUME) {
        dimensionTag = fieldData.secondTag;
        inDimensionProperties = true;
    }
    
    long endPointer = vsi.getFilePointer() + fieldData.dataSize;
    while (vsi.getFilePointer() < endPointer && vsi.getFilePointer() < vsi.length()) {
        long start = vsi.getFilePointer();
        readTags(vsi, populateMetadata || inDimensionProperties, getVolumeName(fieldData.tag));
        long end = vsi.getFilePointer();
        if (start >= end) {
            break;
        }
    }
    
    if (fieldData.tag == DIMENSION_DESCRIPTION_VOLUME) {
        inDimensionProperties = false;
        foundChannelTag = false;
    }
    
    return null;
}

private void processExtendedPropertySetVolume(RandomAccessInputStream vsi, String tagPrefix, 
                                             TagFieldData fieldData, TagFlags flags) throws IOException {
    long start = vsi.getFilePointer();
    String tagName = fieldData.realType == NEW_MDIM_VOLUME_HEADER ? getVolumeName(fieldData.tag) : tagPrefix;
    
    if (tagName.isEmpty() && fieldData.realType == NEW_MDIM_VOLUME_HEADER) {
        tagName = getSpecialVolumeName(fieldData.tag);
    }
    
    readTags(vsi, fieldData.tag != 2037, tagName);
}

private String getSpecialVolumeName(int tag) {
    switch (tag) {
        case Z_START: return "Z start position";
        case Z_INCREMENT: return "Z increment";
        case Z_VALUE: return "Z value";
        default: return "";
    }
}

private String processStandardTag(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix, 
                                 TagFieldData fieldData, TagFlags flags) throws IOException {
    String tagName = getTagName(fieldData.tag);
    String value = flags.inlineData ? String.valueOf(fieldData.dataSize) : " ";
    
    Pyramid pyramid = metadataIndex < 0 ? null : pyramids.get(metadataIndex);
    
    if (!flags.inlineData && fieldData.dataSize > 0) {
        value = readTagValue(vsi, fieldData, pyramid);
    }
    
    if (metadataIndex >= 0) {
        value = processMetadataSpecificTags(fieldData, value, pyramid);
    }
    
    if (fieldData.tag == DOCUMENT_TIME || fieldData.tag == CREATION_TIME) {
        value = DateTools.convertDate(Long.parseLong(value) * 1000, DateTools.UNIX);
    }
    
    if (fieldData.tag == HAS_EXTERNAL_FILE) {
        expectETS = Integer.parseInt(value) == 1;
    }
    
    if (tagName != null && populateMetadata) {
        storeMetadataValue(tagPrefix, tagName, value, fieldData);
    }
    
    return value;
}

private String readTagValue(RandomAccessInputStream vsi, TagFieldData fieldData, Pyramid pyramid) 
        throws IOException {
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
            return readTextValue(vsi, fieldData, pyramid);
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
            return readIntegerArrayValue(vsi, fieldData, pyramid);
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
            return readDoubleArrayValue(vsi, fieldData, pyramid);
        case RGB:
        case BGR:
            return readRGBValue(vsi, fieldData.realType);
        default:
            vsi.skipBytes(fieldData.dataSize);
            return " ";
    }
}

private String readTextValue(RandomAccessInputStream vsi, TagFieldData fieldData, Pyramid pyramid) 
        throws IOException {
    String value = vsi.readString(fieldData.dataSize);
    value = DataTools.stripString(value);
    
    if (fieldData.tag == CHANNEL_NAME) {
        if (pyramid != null) {
            pyramid.channelNames.add(value);
        }
    } else if (fieldData.tag == STACK_NAME && !value.equals("0")) {
        if (pyramid != null && pyramid.name == null) {
            pyramid.name = value;
        }
    }
    
    return value;
}

private String readIntegerArrayValue(RandomAccessInputStream vsi, TagFieldData fieldData, Pyramid pyramid) 
        throws IOException {
    int nIntValues = fieldData.dataSize / 4;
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
    
    updatePyramidWithIntArrayData(fieldData.tag, intValues, pyramid);
    
    return sb.toString();
}

private void updatePyramidWithIntArrayData(int tag, int[] intValues, Pyramid pyramid) {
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

private String readDoubleArrayValue(RandomAccessInputStream vsi, TagFieldData fieldData, Pyramid pyramid) 
        throws IOException {
    int nDoubleValues = fieldData.dataSize / 8;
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
    
    updatePyramidWithDoubleArrayData(fieldData.tag, doubleValues, pyramid);
    processCalibrationFunction(tag, fieldData.realType, nDoubleValues, doubleValues);
    
    return sb.toString();
}

private void updatePyramidWithDoubleArrayData(int tag, double[] doubleValues, Pyramid pyramid) {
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

private void processCalibrationFunction(int tag, int realType, int nDoubleValues, double[] doubleValues) {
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

private String readRGBValue(RandomAccessInputStream vsi, int realType) throws IOException {
    int red, green, blue;
    
    if (realType == RGB) {
        red = vsi.read();
        green = vsi.read();
        blue = vsi.read();
    } else { // BGR
        blue = vsi.read();
        green = vsi.read();
        red = vsi.read();
    }
    
    return "red = " + red + ", green = " + green + ", blue = " + blue;
}

private String processMetadataSpecificTags(TagFieldData fieldData, String value, Pyramid pyramid) {
    try {
        switch (fieldData.tag) {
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
                return processExposureTime(value, pyramid);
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
                return processValueTag(value, pyramid);
            default:
                return value;
        }
    } catch (NumberFormatException e) {
        LOGGER.debug("Could not parse tag " + fieldData.tag, e);
        return value;
    }
}

private String processExposureTime(String value, Pyramid pyramid) {
    if (tagPrefix.length() == 0) {
        pyramid.exposureTimes.add(Long.parseLong(value));
    } else {
        pyramid.defaultExposureTime = Long.parseLong(value);
        pyramid.otherExposureTimes.add(pyramid.defaultExposureTime);
    }
    return value;
}

private String processValueTag(String value, Pyramid pyramid) {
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
    return value;
}

private void storeMetadataValue(String tagPrefix, String tagName, String value, TagFieldData fieldData) {
    if (metadataIndex >= 0) {
        addMetaList(tagPrefix + tagName, value, pyramids.get(metadataIndex).originalMetadata);
    } else if (fieldData.tag != VALUE || tagPrefix.length() > 0) {
        addGlobalMetaList(tagPrefix + tagName, value);
    }
    
    if ("Channel Wavelength Value".equals(tagPrefix + tagName)) {
        channelCount++;
    } else if ("Z valueValue".equals(tagPrefix + tagName)) {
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

private boolean handleNextFieldNavigation(RandomAccessInputStream vsi, TagFieldData fieldData, long fp) 
        throws IOException {
    if (fieldData.nextField == 0 || fieldData.tag == -494804095) {
        if (fp + fieldData.dataSize + 32 < vsi.length() && fp + fieldData.dataSize >= 0) {
            vsi.seek(fp + fieldData.dataSize + 32);
        }
        return false;
    }

    if (fp + fieldData.nextField < vsi.length() && fp + fieldData.nextField >= 0) {
        vsi.seek(fp + fieldData.nextField);
    } else {
        return false;
    }
    
    return true;
}

private boolean isPropertySetVolume(int realType) {
    return realType == PROPERTY_SET_VOLUME || realType == NEW_MDIM_VOLUME_HEADER;
}

// Helper classes to encapsulate data
private static class TagContainerHeader {
    final int headerSize;
    final int version;
    final int volumeVersion;
    final long dataFieldOffset;
    final int flags;
    final int tagCount;

    TagContainerHeader(int headerSize, int version, int volumeVersion, long dataFieldOffset, int flags, int tagCount) {
        this.headerSize = headerSize;
        this.version = version;
        this.volumeVersion = volumeVersion;
        this.dataFieldOffset = dataFieldOffset;
        this.flags = flags;
        this.tagCount = tagCount;
    }
}

private static class TagFieldData {
    final int fieldType;
    final int tag;
    final long nextField;
    final int dataSize;
    final int realType;
    final int secondTag;

    TagFieldData(int fieldType, int tag, long nextField, int dataSize, int realType, int secondTag) {
        this.fieldType = fieldType;
        this.tag = tag;
        this.nextField = nextField;
        this.dataSize = dataSize;
        this.realType = realType;
        this.secondTag = secondTag;
    }
}

private static class TagFlags {
    final boolean extraTag;
    final boolean extendedField;
    final boolean inlineData;
    final boolean array;
    final boolean newVolume;

    TagFlags(int fieldType) {
        this.extraTag = ((fieldType & 0x8000000) >> 27) == 1;
        this.extendedField = ((fieldType & 0x10000000) >> 28) == 1;
        this.inlineData = ((fieldType & 0x40000000) >> 30) == 1;
        this.array = (!inlineData && !extendedField) && ((fieldType & 0x20000000) >> 29) == 1;
        this.newVolume = ((fieldType & 0x80000000) >> 31) == 1;
    }
}