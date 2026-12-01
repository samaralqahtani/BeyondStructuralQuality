private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
    try {
        TagContainerHeader header = readTagContainerHeader(vsi);
        if (header == null) return;

        int tagCount = header.flags & 0xfffffff;
        if (isInvalidTagCount(tagCount, vsi)) return;

        vsi.seek(header.startPosition + header.dataFieldOffset);
        if (isInvalidSeekPosition(vsi)) return;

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
    
    TagContainerHeader header = new TagContainerHeader();
    header.startPosition = startPosition;
    header.headerSize = vsi.readShort(); // should always be 24
    header.version = vsi.readShort(); // always 21321
    header.volumeVersion = vsi.readInt();
    header.dataFieldOffset = vsi.readLong();
    header.flags = vsi.readInt();
    vsi.skipBytes(4);
    
    logHeaderInfo(header);
    return header;
}

private boolean isInvalidTagCount(int tagCount, RandomAccessInputStream vsi) {
    return tagCount > vsi.length();
}

private boolean isInvalidSeekPosition(RandomAccessInputStream vsi) throws IOException {
    return vsi.getFilePointer() >= vsi.length();
}

private void processTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix, 
                        int tagCount, long startPosition) throws IOException {
    LOGGER.debug("parsing {} tags from {}", tagCount, vsi.getFilePointer());

    for (int i = 0; i < tagCount; i++) {
        if (isEndOfStream(vsi)) break;

        TagField field = readTagField(vsi, i);
        if (field == null) continue;

        updateMetadataIndex(field.tag);
        
        Pyramid pyramid = getCurrentPyramid();

        if (field.extendedField && isVolumeHeaderType(field.realType)) {
            processExtendedVolumeHeader(vsi, populateMetadata, field, tagPrefix, pyramid);
        } else if (field.extendedField && isPropertySetVolume(field.realType)) {
            processPropertySetVolume(vsi, field, tagPrefix);
        } else {
            processStandardTag(vsi, populateMetadata, field, tagPrefix, pyramid);
        }

        if (shouldReturnEarly(field.nextField, startPosition, vsi)) {
            return;
        }

        if (!seekToNextField(startPosition, field.nextField, vsi)) {
            break;
        }
    }
}

private boolean isEndOfStream(RandomAccessInputStream vsi) throws IOException {
    return vsi.getFilePointer() + 16 >= vsi.length();
}

private TagField readTagField(RandomAccessInputStream vsi, int index) throws IOException {
    TagField field = new TagField();
    field.index = index;
    field.fieldType = vsi.readInt();
    field.tag = vsi.readInt();
    field.nextField = vsi.readInt() & 0xffffffffL;
    field.dataSize = vsi.readInt();

    field.extraTag = ((field.fieldType & 0x8000000) >> 27) == 1;
    field.extendedField = ((field.fieldType & 0x10000000) >> 28) == 1;
    field.inlineData = ((field.fieldType & 0x40000000) >> 30) == 1;
    field.array = (!field.inlineData && !field.extendedField) && ((field.fieldType & 0x20000000) >> 29) == 1;
    field.newVolume = ((field.fieldType & 0x80000000) >> 31) == 1;
    field.realType = field.fieldType & 0xffffff;

    if (field.extraTag) {
        field.secondTag = vsi.readInt();
    }

    logTagFieldInfo(field);
    
    if (field.tag < 0) {
        if (!field.inlineData && field.dataSize + vsi.getFilePointer() < vsi.length()) {
            vsi.skipBytes(field.dataSize);
        }
        return null;
    }
    
    return field;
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

private Pyramid getCurrentPyramid() {
    return metadataIndex < 0 ? null : pyramids.get(metadataIndex);
}

private boolean isVolumeHeaderType(int realType) {
    return realType == NEW_VOLUME_HEADER;
}

private boolean isPropertySetVolume(int realType) {
    return realType == PROPERTY_SET_VOLUME || realType == NEW_MDIM_VOLUME_HEADER;
}

private void processExtendedVolumeHeader(RandomAccessInputStream vsi, boolean populateMetadata, 
                                       TagField field, String tagPrefix, Pyramid pyramid) throws IOException {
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

private void processPropertySetVolume(RandomAccessInputStream vsi, TagField field, String tagPrefix) throws IOException {
    long start = vsi.getFilePointer();
    String tagName = field.realType == NEW_MDIM_VOLUME_HEADER ? getVolumeName(field.tag) : tagPrefix;
    
    if (tagName.isEmpty() && field.realType == NEW_MDIM_VOLUME_HEADER) {
        tagName = getTagNameForMdimVolume(field.tag);
    }
    
    readTags(vsi, field.tag != 2037, tagName);
}

private String getTagNameForMdimVolume(int tag) {
    switch (tag) {
        case Z_START: return "Z start position";
        case Z_INCREMENT: return "Z increment";
        case Z_VALUE: return "Z value";
        default: return "";
    }
}

private void processStandardTag(RandomAccessInputStream vsi, boolean populateMetadata, 
                               TagField field, String tagPrefix, Pyramid pyramid) throws IOException {
    String tagName = getTagName(field.tag);
    String value = field.inlineData ? String.valueOf(field.dataSize) : " ";

    if (!field.inlineData && field.dataSize > 0) {
        value = readTagValue(vsi, field, pyramid);
    }

    if (metadataIndex >= 0) {
        processPyramidSpecificTags(field, value, pyramid);
    }

    if (field.tag == DOCUMENT_TIME || field.tag == CREATION_TIME) {
        value = DateTools.convertDate(Long.parseLong(value) * 1000, DateTools.UNIX);
    }

    if (field.tag == HAS_EXTERNAL_FILE) {
        expectETS = Integer.parseInt(value) == 1;
    }

    if (tagName != null && populateMetadata) {
        storeMetadata(tagPrefix, field, tagName, value);
    }

    String storedValue = value;
    if (inDimensionProperties) {
        processDimensionProperties(field, storedValue, pyramid);
    }
}

private String readTagValue(RandomAccessInputStream vsi, TagField field, Pyramid pyramid) throws IOException {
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
            return readStringTag(vsi, field, pyramid);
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
            return readIntArrayTag(vsi, field, pyramid);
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
            return readDoubleArrayTag(vsi, field, pyramid);
        case RGB:
            return readRgbTag(vsi);
        case BGR:
            return readBgrTag(vsi);
        default:
            return " ";
    }
}

private String readStringTag(RandomAccessInputStream vsi, TagField field, Pyramid pyramid) throws IOException {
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

private String readIntArrayTag(RandomAccessInputStream vsi, TagField field, Pyramid pyramid) throws IOException {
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
    
    updatePyramidWithIntValues(field, intValues, pyramid);
    return sb.toString();
}

private void updatePyramidWithIntValues(TagField field, int[] intValues, Pyramid pyramid) {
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
}

private String readDoubleArrayTag(RandomAccessInputStream vsi, TagField field, Pyramid pyramid) throws IOException {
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
    
    updatePyramidWithDoubleValues(field, doubleValues, pyramid);
    processCalibrationFunction(field, doubleValues);
    
    return sb.toString();
}

private void updatePyramidWithDoubleValues(TagField field, double[] doubleValues, Pyramid pyramid) {
    if (field.tag == RWC_FRAME_SCALE) {
        if (pyramid != null && pyramid.physicalSizeX == null) {
            pyramid.physicalSizeX = doubleValues[0];
            pyramid.physicalSizeY = doubleValues[1];
        }
    } else if (field.tag == RWC_FRAME_ORIGIN) {
        if (pyramid != null && pyramid.originX == null) {
            pyramid.originX = doubleValues[0];
            pyramid.originY = doubleValues[1];
        }
    }
}

private void processCalibrationFunction(TagField field, double[] doubleValues) {
    if (field.tag == VALUE && "Calibration Function ".equals("") && field.realType == DOUBLE_2
            && doubleValues.length >= 4 && (doubleValues.length % 2) == 0) {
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

private String readRgbTag(RandomAccessInputStream vsi) throws IOException {
    int red = vsi.read();
    int green = vsi.read();
    int blue = vsi.read();
    return "red = " + red + ", green = " + green + ", blue = " + blue;
}

private String readBgrTag(RandomAccessInputStream vsi) throws IOException {
    int blue = vsi.read();
    int green = vsi.read();
    int red = vsi.read();
    return "red = " + red + ", green = " + green + ", blue = " + blue;
}

private void processPyramidSpecificTags(TagField field, String value, Pyramid pyramid) {
    try {
        switch (field.tag) {
            case STACK_TYPE:
                // value = getStackType(value); - handled outside
                break;
            case DEVICE_SUBTYPE:
                // value = getDeviceSubtype(value); - handled outside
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
                handleExposureTime(field, value, pyramid);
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
                handleValueTag(field, value, pyramid);
                break;
        }
    } catch (NumberFormatException e) {
        LOGGER.debug("Could not parse tag " + field.tag, e);
    }
}

private void handleExposureTime(TagField field, String value, Pyramid pyramid) {
    if ("".length() == 0) {
        pyramid.exposureTimes.add(Long.parseLong(value));
    } else {
        pyramid.defaultExposureTime = Long.parseLong(value);
        pyramid.otherExposureTimes.add(pyramid.defaultExposureTime);
    }
}

private void handleValueTag(TagField field, String value, Pyramid pyramid) {
    if ("".equals("Channel Wavelength ")) {
        pyramid.channelWavelengths.add(DataTools.parseDouble(value));
    } else if ("".startsWith("Objective Working Distance")) {
        pyramid.workingDistance = DataTools.parseDouble(value);
    } else if ("".equals("Z start position")) {
        pyramid.zStart = DataTools.parseDouble(value);
    } else if ("".equals("Z increment")) {
        pyramid.zIncrement = DataTools.parseDouble(value);
    } else if ("".equals("Z value")) {
        pyramid.zValues.add(DataTools.parseDouble(value));
    } else if ("".equals("Timestamp ")) {
        pyramid.tValues.add(DataTools.parseDouble(value));
    }
}

private void storeMetadata(String tagPrefix, TagField field, String tagName, String value) {
    if (metadataIndex >= 0) {
        addMetaList(tagPrefix + tagName, value, pyramids.get(metadataIndex).originalMetadata);
    } else if (field.tag != VALUE || tagPrefix.length() > 0) {
        addGlobalMetaList(tagPrefix + tagName, value);
    }
    
    if ("Channel Wavelength Value".equals(tagPrefix + tagName)) {
        channelCount++;
    } else if ("Z valueValue".equals(tagPrefix + tagName)) {
        zCount++;
    }
}

private void processDimensionProperties(TagField field, String storedValue, Pyramid pyramid) {
    if (field.tag == Z_START && !pyramid.dimensionOrdering.containsValue(dimensionTag)) {
        pyramid.dimensionOrdering.put("Z", dimensionTag);
    } else if ((field.tag == TIME_START || field.tag == DIMENSION_VALUE_ID) &&
               !pyramid.dimensionOrdering.containsValue(dimensionTag)) {
        pyramid.dimensionOrdering.put("T", dimensionTag);
    } else if (field.tag == LAMBDA_START &&
               !pyramid.dimensionOrdering.containsValue(dimensionTag)) {
        pyramid.dimensionOrdering.put("L", dimensionTag);
    } else if (field.tag == CHANNEL_PROPERTIES && foundChannelTag &&
               !pyramid.dimensionOrdering.containsValue(dimensionTag)) {
        pyramid.dimensionOrdering.put("C", dimensionTag);
    } else if (field.tag == CHANNEL_PROPERTIES) {
        foundChannelTag = true;
    } else if (field.tag == DIMENSION_MEANING && storedValue != null) {
        processDimensionMeaning(storedValue, pyramid);
    }
}

private void processDimensionMeaning(String storedValue, Pyramid pyramid) {
    int dimension = -1;
    try {
        dimension = Integer.parseInt(storedValue);
    } catch (NumberFormatException e) {
        // Handle exception silently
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
            // Do nothing for invalid dimensions
    }
}

private boolean shouldReturnEarly(long nextField, long startPosition, RandomAccessInputStream vsi) throws IOException {
    return nextField == 0 || tag == -494804095 ||
           (startPosition + field.dataSize + 32 < vsi.length() && startPosition + field.dataSize >= 0);
}

private boolean seekToNextField(long startPosition, long nextField, RandomAccessInputStream vsi) throws IOException {
    if (startPosition + nextField < vsi.length() && startPosition + nextField >= 0) {
        vsi.seek(startPosition + nextField);
        return true;
    }
    return false;
}

private void logHeaderInfo(TagContainerHeader header) {
    LOGGER.debug("  headerSize = {}", header.headerSize);
    LOGGER.debug("  version = {}", header.version);
    LOGGER.debug("  volumeVersion = {}", header.volumeVersion);
    LOGGER.debug("  dataFieldOffset = {}", header.dataFieldOffset);
    LOGGER.debug("  flags = {}", header.flags);
}

private void logTagFieldInfo(TagField field) {
    LOGGER.debug("  tag #{}: fieldType={}, tag={}, nextField={}, dataSize={}",
                 new Object[]{field.index, field.fieldType, field.tag, field.nextField, field.dataSize});
    LOGGER.debug("  inlineData = {}", field.inlineData);
    LOGGER.debug("  extraTag = {}", field.extraTag);
    LOGGER.debug("  extendedField = {}", field.extendedField);
    LOGGER.debug("  realType = {}", field.realType);
}

// Helper classes to encapsulate data
private static class TagContainerHeader {
    long startPosition;
    int headerSize;
    int version;
    int volumeVersion;
    long dataFieldOffset;
    int flags;
}

private static class TagField {
    int index;
    int fieldType;
    int tag;
    long nextField;
    int dataSize;
    boolean extraTag;
    boolean extendedField;
    boolean inlineData;
    boolean array;
    boolean newVolume;
    int realType;
    int secondTag = -1;
}