private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
    try {
        TagContainerHeader header = readTagContainerHeader(vsi);
        if (header == null) return;

        int tagCount = header.flags & 0xfffffff;
        if (shouldSkipTagProcessing(header, tagCount)) return;

        vsi.seek(header.fp + header.dataFieldOffset);
        if (isInvalidPosition(vsi)) return;

        processTags(vsi, populateMetadata, tagPrefix, tagCount);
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
    TagContainerHeader header = new TagContainerHeader();
    header.fp = fp;
    header.headerSize = vsi.readShort();
    header.version = vsi.readShort();
    header.volumeVersion = vsi.readInt();
    header.dataFieldOffset = vsi.readLong();
    header.flags = vsi.readInt();
    vsi.skipBytes(4);
    
    logHeaderInfo(header);
    return header;
}

private boolean shouldSkipTagProcessing(TagContainerHeader header, int tagCount) {
    return header.fp + header.dataFieldOffset < 0 || tagCount > header.dataFieldOffset;
}

private boolean isInvalidPosition(RandomAccessInputStream vsi) throws IOException {
    return vsi.getFilePointer() >= vsi.length();
}

private void processTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix, int tagCount) 
        throws IOException, FormatException {
    for (int i = 0; i < tagCount; i++) {
        if (vsi.getFilePointer() + 16 >= vsi.length()) {
            break;
        }

        TagField field = readTagField(vsi, i);
        if (field == null) break;

        updateMetadataIndex(field.tag);
        
        if (field.extendedField && isVolumeHeaderType(field.realType)) {
            processExtendedVolumeHeader(vsi, populateMetadata, tagPrefix, field);
        } else if (field.extendedField && isPropertySetVolume(field.realType)) {
            processPropertySetVolume(vsi, tagPrefix, field);
        } else {
            processRegularTag(vsi, populateMetadata, tagPrefix, field);
        }

        if (shouldReturnEarly(field.nextField, vsi)) {
            return;
        }

        if (shouldBreakLoop(field.nextField, vsi)) {
            break;
        }
    }
}

private TagField readTagField(RandomAccessInputStream vsi, int index) throws IOException {
    TagField field = new TagField();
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
    
    logTagInfo(index, field);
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

private boolean isVolumeHeaderType(int realType) {
    return realType == NEW_VOLUME_HEADER;
}

private boolean isPropertySetVolume(int realType) {
    return realType == PROPERTY_SET_VOLUME || realType == NEW_MDIM_VOLUME_HEADER;
}

private void processExtendedVolumeHeader(RandomAccessInputStream vsi, boolean populateMetadata, 
                                       String tagPrefix, TagField field) throws IOException {
    if (field.tag == DIMENSION_DESCRIPTION_VOLUME) {
        dimensionTag = field.secondTag;
        inDimensionProperties = true;
    }
    
    long endPointer = vsi.getFilePointer() + field.dataSize;
    processNestedTags(vsi, populateMetadata, tagPrefix, field, endPointer);
    
    if (field.tag == DIMENSION_DESCRIPTION_VOLUME) {
        inDimensionProperties = false;
        foundChannelTag = false;
    }
}

private void processNestedTags(RandomAccessInputStream vsi, boolean populateMetadata, 
                              String tagPrefix, TagField field, long endPointer) throws IOException {
    while (vsi.getFilePointer() < endPointer && vsi.getFilePointer() < vsi.length()) {
        long start = vsi.getFilePointer();
        readTags(vsi, populateMetadata || inDimensionProperties, getVolumeName(field.tag));
        long end = vsi.getFilePointer();
        if (start >= end) {
            break;
        }
    }
}

private void processPropertySetVolume(RandomAccessInputStream vsi, String tagPrefix, TagField field) 
        throws IOException {
    long start = vsi.getFilePointer();
    String tagName = field.realType == NEW_MDIM_VOLUME_HEADER ? getVolumeName(field.tag) : tagPrefix;
    if (tagName.isEmpty() && field.realType == NEW_MDIM_VOLUME_HEADER) {
        tagName = getTagNameForEmpty(tagName, field.tag);
    }
    readTags(vsi, field.tag != 2037, tagName);
}

private String getTagNameForEmpty(String tagName, int tag) {
    switch (tag) {
        case Z_START: return "Z start position";
        case Z_INCREMENT: return "Z increment";
        case Z_VALUE: return "Z value";
        default: return tagName;
    }
}

private void processRegularTag(RandomAccessInputStream vsi, boolean populateMetadata, 
                             String tagPrefix, TagField field) throws IOException {
    String tagName = getTagName(field.tag);
    String value = field.inlineData ? String.valueOf(field.dataSize) : " ";
    
    Pyramid pyramid = metadataIndex < 0 ? null : pyramids.get(metadataIndex);
    
    if (!field.inlineData && field.dataSize > 0) {
        value = readTagValue(vsi, field, pyramid);
    }
    
    processPyramidMetadata(field, value, pyramid);
    processSpecialCases(field, value);
    
    if (tagName != null && populateMetadata) {
        storeMetadata(tagPrefix, tagName, value, pyramid);
    }
    
    processDimensionProperties(field, value);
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
            return String.valueOf(vsi.readBoolean());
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
            return readDoubleArrayValue(vsi, field, pyramid);
        case RGB:
            return readRGBValue(vsi);
        case BGR:
            return readBGRValue(vsi);
        default:
            vsi.skipBytes(field.dataSize);
            return "";
    }
}

private String readStringValue(RandomAccessInputStream vsi, TagField field, Pyramid pyramid) throws IOException {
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
    
    processIntegerArraySpecialCases(field, intValues, pyramid);
    return sb.toString();
}

private void processIntegerArraySpecialCases(TagField field, int[] intValues, Pyramid pyramid) {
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

private String readDoubleArrayValue(RandomAccessInputStream vsi, TagField field, Pyramid pyramid) throws IOException {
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
    
    processDoubleArraySpecialCases(field, doubleValues, pyramid);
    return sb.toString();
}

private void processDoubleArraySpecialCases(TagField field, double[] doubleValues, Pyramid pyramid) {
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
    } else if (field.tag == VALUE && "Calibration Function ".equals(tagPrefix) && 
               field.realType == DOUBLE_2 && (doubleValues.length % 2) == 0) {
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

private void processPyramidMetadata(TagField field, String value, Pyramid pyramid) {
    if (metadataIndex < 0 || pyramid == null) return;
    
    try {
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
    } catch (NumberFormatException e) {
        LOGGER.debug("Could not parse tag " + field.tag, e);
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

private void processSpecialCases(TagField field, String value) {
    if (field.tag == DOCUMENT_TIME || field.tag == CREATION_TIME) {
        value = DateTools.convertDate(Long.parseLong(value) * 1000, DateTools.UNIX);
    }
    
    if (field.tag == HAS_EXTERNAL_FILE) {
        expectETS = Integer.parseInt(value) == 1;
    }
}

private void storeMetadata(String tagPrefix, String tagName, String value, Pyramid pyramid) {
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

private void processDimensionProperties(TagField field, String storedValue) {
    if (!inDimensionProperties) return;
    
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
        processDimensionMeaning(field, storedValue, p);
    }
}

private void processDimensionMeaning(TagField field, String storedValue, Pyramid p) {
    int dimension = -1;
    try {
        dimension = Integer.parseInt(storedValue);
    } catch (NumberFormatException e) { }
    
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

private boolean shouldReturnEarly(long nextField, RandomAccessInputStream vsi) throws IOException {
    return nextField == 0 || field.tag == -494804095;
}

private boolean shouldBreakLoop(long nextField, RandomAccessInputStream vsi) throws IOException {
    long fp = vsi.getFilePointer();
    return !(fp + nextField < vsi.length() && fp + nextField >= 0);
}

private void logHeaderInfo(TagContainerHeader header) {
    LOGGER.debug("  headerSize = {}", header.headerSize);
    LOGGER.debug("  version = {}", header.version);
    LOGGER.debug("  volumeVersion = {}", header.volumeVersion);
    LOGGER.debug("  dataFieldOffset = {}", header.dataFieldOffset);
    LOGGER.debug("  flags = {}", header.flags);
}

private void logTagInfo(int index, TagField field) {
    LOGGER.debug("  tag #{}: fieldType={}, tag={}, nextField={}, dataSize={}",
                 new Object[]{index, field.fieldType, field.tag, field.nextField, field.dataSize});
    LOGGER.debug("  inlineData = {}", field.inlineData);
    LOGGER.debug("  extraTag = {}", field.extraTag);
    LOGGER.debug("  extendedField = {}", field.extendedField);
    LOGGER.debug("  realType = {}", field.realType);
}

// Helper classes to encapsulate data
private static class TagContainerHeader {
    long fp;
    int headerSize;
    int version;
    int volumeVersion;
    long dataFieldOffset;
    int flags;
}

private static class TagField {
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