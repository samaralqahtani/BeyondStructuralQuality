private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
    try {
        TagContainerHeader header = readTagContainerHeader(vsi);
        if (header == null) return;

        int tagCount = header.flags & 0xfffffff;
        if (tagCount > vsi.length()) return;

        vsi.seek(header.startPosition + header.dataFieldOffset);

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

    if (startPosition + dataFieldOffset < 0) {
        return null;
    }

    vsi.seek(startPosition + dataFieldOffset);
    if (vsi.getFilePointer() >= vsi.length()) {
        return null;
    }

    return new TagContainerHeader(startPosition, dataFieldOffset, flags);
}

private void processTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix, 
                        int tagCount, long containerStartPosition) throws IOException {
    LOGGER.debug("parsing {} tags from {}", tagCount, vsi.getFilePointer());

    for (int i = 0; i < tagCount; i++) {
        if (vsi.getFilePointer() + 16 >= vsi.length()) {
            break;
        }

        TagField field = readTagField(vsi, i);
        if (field == null) return;

        updateMetadataIndex(field.tag);
        
        if (shouldProcessExtendedField(field)) {
            processExtendedField(vsi, populateMetadata, tagPrefix, field, containerStartPosition);
        } else {
            processRegularField(vsi, populateMetadata, tagPrefix, field);
        }

        if (inDimensionProperties) {
            updateDimensionOrdering(field);
        }

        if (shouldExitProcessing(field, containerStartPosition)) {
            return;
        }

        if (!seekToNextField(vsi, containerStartPosition, field.nextField)) {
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

    return new TagField(fieldType, tag, nextField, dataSize, realType, extraTag, 
                       extendedField, inlineData, array, newVolume, secondTag);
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

private boolean shouldProcessExtendedField(TagField field) {
    return field.extendedField && (field.realType == NEW_VOLUME_HEADER || 
                                  field.realType == PROPERTY_SET_VOLUME || 
                                  field.realType == NEW_MDIM_VOLUME_HEADER);
}

private void processExtendedField(RandomAccessInputStream vsi, boolean populateMetadata, 
                                 String tagPrefix, TagField field, long containerStartPosition) throws IOException {
    if (field.realType == NEW_VOLUME_HEADER) {
        processNewVolumeHeader(vsi, populateMetadata, tagPrefix, field, containerStartPosition);
    } else {
        processPropertySetVolume(vsi, tagPrefix, field);
    }
}

private void processNewVolumeHeader(RandomAccessInputStream vsi, boolean populateMetadata, 
                                   String tagPrefix, TagField field, long containerStartPosition) throws IOException {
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

private void processPropertySetVolume(RandomAccessInputStream vsi, String tagPrefix, TagField field) throws IOException {
    long start = vsi.getFilePointer();
    String tagName = field.realType == NEW_MDIM_VOLUME_HEADER ? getVolumeName(field.tag) : tagPrefix;
    
    if (tagName.isEmpty() && field.realType == NEW_MDIM_VOLUME_HEADER) {
        tagName = getTagNameForEmptyHeader(field.tag);
    }
    
    readTags(vsi, field.tag != 2037, tagName);
}

private String getTagNameForEmptyHeader(int tag) {
    switch (tag) {
        case Z_START:
            return "Z start position";
        case Z_INCREMENT:
            return "Z increment";
        case Z_VALUE:
            return "Z value";
        default:
            return "";
    }
}

private void processRegularField(RandomAccessInputStream vsi, boolean populateMetadata, 
                                String tagPrefix, TagField field) throws IOException {
    String tagName = getTagName(field.tag);
    String value = field.inlineData ? String.valueOf(field.dataSize) : " ";
    String storedValue = null;

    Pyramid pyramid = metadataIndex < 0 ? null : pyramids.get(metadataIndex);

    if (!field.inlineData && field.dataSize > 0) {
        value = readFieldValue(vsi, field, pyramid);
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
        storeMetadataValue(tagPrefix, tagName, value, pyramid);
        updateCounters(tagPrefix, tagName);
    }
    
    storedValue = value;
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
            return readDoubleArrayValue(vsi, field, tagPrefix);
        case RGB:
        case BGR:
            return readRGBValue(vsi, field.realType);
        default:
            vsi.skipBytes(field.dataSize);
            return " ";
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
    
    updatePyramidFromIntArray(field, intValues, pyramid);
    return sb.toString();
}

private void updatePyramidFromIntArray(TagField field, int[] intValues, Pyramid pyramid) {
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
    
    processCalibrationFunction(field, doubleValues, tagPrefix);
    return sb.toString();
}

private void processCalibrationFunction(TagField field, double[] doubleValues, String tagPrefix) {
    if (field.tag == VALUE && "Calibration Function ".equals(tagPrefix) && 
        field.realType == DOUBLE_2 && (doubleValues.length % 2) == 0) {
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

private String processPyramidMetadata(TagField field, String value, Pyramid pyramid, String tagPrefix) {
    try {
        switch (field.tag) {
            case STACK_TYPE:
                return getStackType(value);
            case DEVICE_SUBTYPE:
                String deviceSubtype = getDeviceSubtype(value);
                pyramid.deviceTypes.add(deviceSubtype);
                return deviceSubtype;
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
                processExposureTime(field, value, pyramid, tagPrefix);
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
            case GREEN_GAIN:
            case BLUE_GAIN:
                processColorGain(field.tag, value, pyramid);
                break;
            case RED_OFFSET:
            case GREEN_OFFSET:
            case BLUE_OFFSET:
                processColorOffset(field.tag, value, pyramid);
                break;
            case DEFAULT_BACKGROUND_COLOR:
                pyramid.fillColor = Byte.parseByte(value);
                break;
            case VALUE:
                processValueTag(field, value, pyramid, tagPrefix);
                break;
        }
    } catch (NumberFormatException e) {
        LOGGER.debug("Could not parse tag " + field.tag, e);
    }
    
    return value;
}

private void processExposureTime(TagField field, String value, Pyramid pyramid, String tagPrefix) {
    long exposureTime = Long.parseLong(value);
    if (tagPrefix.length() == 0) {
        pyramid.exposureTimes.add(exposureTime);
    } else {
        pyramid.defaultExposureTime = exposureTime;
        pyramid.otherExposureTimes.add(exposureTime);
    }
}

private void processColorGain(int tag, String value, Pyramid pyramid) {
    double gain = DataTools.parseDouble(value);
    switch (tag) {
        case RED_GAIN:
            pyramid.redGain = gain;
            break;
        case GREEN_GAIN:
            pyramid.greenGain = gain;
            break;
        case BLUE_GAIN:
            pyramid.blueGain = gain;
            break;
    }
}

private void processColorOffset(int tag, String value, Pyramid pyramid) {
    double offset = DataTools.parseDouble(value);
    switch (tag) {
        case RED_OFFSET:
            pyramid.redOffset = offset;
            break;
        case GREEN_OFFSET:
            pyramid.greenOffset = offset;
            break;
        case BLUE_OFFSET:
            pyramid.blueOffset = offset;
            break;
    }
}

private void processValueTag(TagField field, String value, Pyramid pyramid, String tagPrefix) {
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

private void storeMetadataValue(String tagPrefix, String tagName, String value, Pyramid pyramid) {
    if (metadataIndex >= 0) {
        addMetaList(tagPrefix + tagName, value, pyramids.get(metadataIndex).originalMetadata);
    } else if (tagName != null || tagPrefix.length() > 0) {
        addGlobalMetaList(tagPrefix + tagName, value);
    }
}

private void updateCounters(String tagPrefix, String tagName) {
    String fullName = tagPrefix + tagName;
    if ("Channel Wavelength Value".equals(fullName)) {
        channelCount++;
    } else if ("Z valueValue".equals(fullName)) {
        zCount++;
    }
}

private void updateDimensionOrdering(TagField field) {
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
    } else if (field.tag == DIMENSION_MEANING) {
        processDimensionMeaning(field, p);
    }
}

private void processDimensionMeaning(TagField field, Pyramid p) {
    int dimension = -1;
    try {
        dimension = Integer.parseInt(field.storedValue);
    } catch (NumberFormatException e) {
        // Ignore parsing errors
    }
    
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
            // Do nothing for invalid dimensions
            break;
    }
}

private boolean shouldExitProcessing(TagField field, long containerStartPosition) {
    return field.nextField == 0 || field.tag == -494804095;
}

private boolean seekToNextField(RandomAccessInputStream vsi, long containerStartPosition, long nextField) throws IOException {
    if (containerStartPosition + nextField < vsi.length() && containerStartPosition + nextField >= 0) {
        vsi.seek(containerStartPosition + nextField);
        return true;
    }
    return false;
}

// Helper classes to encapsulate data
private static class TagContainerHeader {
    final long startPosition;
    final long dataFieldOffset;
    final int flags;

    TagContainerHeader(long startPosition, long dataFieldOffset, int flags) {
        this.startPosition = startPosition;
        this.dataFieldOffset = dataFieldOffset;
        this.flags = flags;
    }
}

private static class TagField {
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

    TagField(int fieldType, int tag, long nextField, int dataSize, int realType,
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