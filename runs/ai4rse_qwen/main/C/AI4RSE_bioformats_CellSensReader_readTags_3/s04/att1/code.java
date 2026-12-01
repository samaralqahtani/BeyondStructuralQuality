private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
    try {
        TagContainerHeader header = readTagContainerHeader(vsi);
        if (header == null) return;

        int tagCount = header.flags & 0xfffffff;
        if (isInvalidTagCount(tagCount, vsi)) return;

        vsi.seek(header.startPointer + header.dataFieldOffset);
        if (isInvalidPosition(vsi)) return;

        processTags(vsi, populateMetadata, tagPrefix, tagCount, header.startPointer);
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
    
    LOGGER.debug("  headerSize = {}", headerSize);
    LOGGER.debug("  version = {}", version);
    LOGGER.debug("  volumeVersion = {}", volumeVersion);
    LOGGER.debug("  dataFieldOffset = {}", dataFieldOffset);
    LOGGER.debug("  flags = {}", flags);
    
    return new TagContainerHeader(fp, headerSize, version, volumeVersion, dataFieldOffset, flags);
}

private boolean isInvalidTagCount(int tagCount, RandomAccessInputStream vsi) {
    return tagCount > vsi.length();
}

private boolean isInvalidPosition(RandomAccessInputStream vsi) throws IOException {
    return vsi.getFilePointer() >= vsi.length();
}

private void processTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix, 
                        int tagCount, long startPointer) throws IOException, FormatException {
    for (int i = 0; i < tagCount; i++) {
        if (vsi.getFilePointer() + 16 >= vsi.length()) {
            break;
        }

        TagField tagField = readTagField(vsi, i);
        if (tagField == null) return;

        updateMetadataIndex(tagField.tag);
        
        while (metadataIndex >= pyramids.size()) {
            pyramids.add(new Pyramid());
        }

        Pyramid pyramid = metadataIndex < 0 ? null : pyramids.get(metadataIndex);

        if (tagField.extendedField && tagField.realType == NEW_VOLUME_HEADER) {
            handleExtendedVolumeHeader(vsi, populateMetadata, tagField, tagPrefix, startPointer);
        } else if (tagField.extendedField && (tagField.realType == PROPERTY_SET_VOLUME ||
                   tagField.realType == NEW_MDIM_VOLUME_HEADER)) {
            handlePropertySetVolume(vsi, tagField, tagPrefix);
        } else {
            processTagValue(vsi, populateMetadata, tagPrefix, tagField, pyramid);
        }

        if (inDimensionProperties) {
            updateDimensionOrdering(tagField, pyramid);
        }

        if (!seekToNextField(vsi, startPointer, tagField.nextField, tagField.dataSize)) {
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
    boolean array = (!inlineData && !extendedField) &&
        ((fieldType & 0x20000000) >> 29) == 1;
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

    return new TagField(fieldType, tag, nextField, dataSize, realType, 
                       extraTag, extendedField, inlineData, array, newVolume, secondTag);
}

private void updateMetadataIndex(int tag) {
    if (tag == EXTERNAL_FILE_PROPERTIES && previousTag == IMAGE_FRAME_VOLUME) {
        metadataIndex++;
    } else if (tag == DOCUMENT_PROPERTIES || tag == SLIDE_PROPERTIES) {
        metadataIndex = -1;
    }
    previousTag = tag;
}

private void handleExtendedVolumeHeader(RandomAccessInputStream vsi, boolean populateMetadata, 
                                       TagField tagField, String tagPrefix, long startPointer) 
                                       throws IOException, FormatException {
    if (tagField.tag == DIMENSION_DESCRIPTION_VOLUME) {
        dimensionTag = tagField.secondTag;
        inDimensionProperties = true;
    }
    
    long endPointer = vsi.getFilePointer() + tagField.dataSize;
    while (vsi.getFilePointer() < endPointer && vsi.getFilePointer() < vsi.length()) {
        long startPosition = vsi.getFilePointer();
        readTags(vsi, populateMetadata || inDimensionProperties, getVolumeName(tagField.tag));
        long endPosition = vsi.getFilePointer();
        if (startPosition >= endPosition) {
            break;
        }
    }
    
    if (tagField.tag == DIMENSION_DESCRIPTION_VOLUME) {
        inDimensionProperties = false;
        foundChannelTag = false;
    }
}

private void handlePropertySetVolume(RandomAccessInputStream vsi, TagField tagField, String tagPrefix) 
                                    throws IOException {
    long startPosition = vsi.getFilePointer();
    String tagName = tagField.realType == NEW_MDIM_VOLUME_HEADER ?
        getVolumeName(tagField.tag) : tagPrefix;
        
    if (tagName.isEmpty() && tagField.realType == NEW_MDIM_VOLUME_HEADER) {
        switch (tagField.tag) {
            case Z_START:
                tagName = "Z start position";
                break;
            case Z_INCREMENT:
                tagName = "Z increment";
                break;
            case Z_VALUE:
                tagName = "Z value";
                break;
        }
    }
    readTags(vsi, tagField.tag != 2037, tagName);
}

private void processTagValue(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix,
                            TagField tagField, Pyramid pyramid) throws IOException {
    String tagName = getTagName(tagField.tag);
    String value = tagField.inlineData ? String.valueOf(tagField.dataSize) : " ";

    if (!tagField.inlineData && tagField.dataSize > 0) {
        value = readValueByType(vsi, tagField, pyramid);
    }

    processPyramidMetadata(tagField, value, pyramid);
    processSpecialTags(tagField, value);
    
    if (tagName != null && populateMetadata) {
        storeMetadata(tagPrefix, tagName, value, pyramid);
    }
    
    processDimensionProperties(tagField, value);
    
    if (tagField.nextField == 0 || tagField.tag == -494804095) {
        return;
    }
}

private String readValueByType(RandomAccessInputStream vsi, TagField tagField, Pyramid pyramid) 
                              throws IOException {
    switch (tagField.realType) {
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
            return readStringValue(vsi, tagField, pyramid);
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
            return readIntegerArrayValue(vsi, tagField, pyramid);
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
            return readDoubleArrayValue(vsi, tagField, tagPrefix);
        case RGB:
            return readRGBValue(vsi);
        case BGR:
            return readBGRValue(vsi);
        default:
            vsi.skipBytes(tagField.dataSize);
            return "";
    }
}

private String readStringValue(RandomAccessInputStream vsi, TagField tagField, Pyramid pyramid) 
                             throws IOException {
    String value = vsi.readString(tagField.dataSize);
    value = DataTools.stripString(value);

    if (tagField.tag == CHANNEL_NAME) {
        if (pyramid != null) {
            pyramid.channelNames.add(value);
        }
    } else if (tagField.tag == STACK_NAME && !value.equals("0")) {
        if (pyramid != null && pyramid.name == null) {
            pyramid.name = value;
        }
    }
    return value;
}

private String readIntegerArrayValue(RandomAccessInputStream vsi, TagField tagField, Pyramid pyramid) 
                                   throws IOException {
    int nIntValues = tagField.dataSize / 4;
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

    if (tagField.tag == IMAGE_BOUNDARY) {
        if (pyramid != null && pyramid.width == null) {
            pyramid.width = intValues[2];
            pyramid.height = intValues[3];
        }
    } else if (tagField.tag == TILE_ORIGIN) {
        if (pyramid != null) {
            pyramid.tileOriginX = intValues[0];
            pyramid.tileOriginY = intValues[1];
        }
    }
    
    return value;
}

private String readDoubleArrayValue(RandomAccessInputStream vsi, TagField tagField, String tagPrefix) 
                                  throws IOException {
    int nDoubleValues = tagField.dataSize / 8;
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
    
    String value = sb.toString();

    if (tagField.tag == RWC_FRAME_SCALE) {
        updatePyramidScale(pyramid, doubleValues);
    } else if (tagField.tag == RWC_FRAME_ORIGIN) {
        updatePyramidOrigin(pyramid, doubleValues);
    } else if (tagField.tag == VALUE && "Calibration Function ".equals(tagPrefix) &&
               tagField.realType == DOUBLE_2 && nDoubleValues >= 4 && (nDoubleValues % 2) == 0) {
        processCalibrationFunction(doubleValues);
    }
    
    return value;
}

private void updatePyramidScale(Pyramid pyramid, double[] doubleValues) {
    if (pyramid != null && pyramid.physicalSizeX == null) {
        pyramid.physicalSizeX = doubleValues[0];
        pyramid.physicalSizeY = doubleValues[1];
    }
}

private void updatePyramidOrigin(Pyramid pyramid, double[] doubleValues) {
    if (pyramid != null && pyramid.originX == null) {
        pyramid.originX = doubleValues[0];
        pyramid.originY = doubleValues[1];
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

private void processPyramidMetadata(TagField tagField, String value, Pyramid pyramid) {
    if (metadataIndex < 0 || pyramid == null) return;
    
    try {
        switch (tagField.tag) {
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
                processExposureTime(tagField, value, pyramid);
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
        }
    } catch (NumberFormatException e) {
        LOGGER.debug("Could not parse tag " + tagField.tag, e);
    }
}

private void processExposureTime(TagField tagField, String value, Pyramid pyramid) {
    if (tagPrefix.length() == 0) {
        pyramid.exposureTimes.add(Long.parseLong(value));
    } else {
        pyramid.defaultExposureTime = Long.parseLong(value);
        pyramid.otherExposureTimes.add(pyramid.defaultExposureTime);
    }
}

private void processSpecialTags(TagField tagField, String value) {
    if (tagField.tag == DOCUMENT_TIME || tagField.tag == CREATION_TIME) {
        value = DateTools.convertDate(Long.parseLong(value) * 1000, DateTools.UNIX);
    }

    if (tagField.tag == HAS_EXTERNAL_FILE) {
        expectETS = Integer.parseInt(value) == 1;
    }
}

private void storeMetadata(String tagPrefix, String tagName, String value, Pyramid pyramid) {
    if (metadataIndex >= 0) {
        addMetaList(tagPrefix + tagName, value, pyramids.get(metadataIndex).originalMetadata);
    } else if (tagField.tag != VALUE || tagPrefix.length() > 0) {
        addGlobalMetaList(tagPrefix + tagName, value);
    }
    
    if ("Channel Wavelength Value".equals(tagPrefix + tagName)) {
        channelCount++;
    } else if ("Z valueValue".equals(tagPrefix + tagName)) {
        zCount++;
    }
}

private void updateDimensionOrdering(TagField tagField, Pyramid pyramid) {
    if (tagField.tag == Z_START && !pyramid.dimensionOrdering.containsValue(dimensionTag)) {
        pyramid.dimensionOrdering.put("Z", dimensionTag);
    } else if ((tagField.tag == TIME_START || tagField.tag == DIMENSION_VALUE_ID) &&
               !pyramid.dimensionOrdering.containsValue(dimensionTag)) {
        pyramid.dimensionOrdering.put("T", dimensionTag);
    } else if (tagField.tag == LAMBDA_START &&
               !pyramid.dimensionOrdering.containsValue(dimensionTag)) {
        pyramid.dimensionOrdering.put("L", dimensionTag);
    } else if (tagField.tag == CHANNEL_PROPERTIES && foundChannelTag &&
               !pyramid.dimensionOrdering.containsValue(dimensionTag)) {
        pyramid.dimensionOrdering.put("C", dimensionTag);
    } else if (tagField.tag == CHANNEL_PROPERTIES) {
        foundChannelTag = true;
    } else if (tagField.tag == DIMENSION_MEANING && storedValue != null) {
        processDimensionMeaning(tagField, pyramid);
    }
}

private void processDimensionMeaning(TagField tagField, Pyramid pyramid) {
    int dimension = -1;
    try {
        dimension = Integer.parseInt(storedValue);
    } catch (NumberFormatException e) {}
    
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
        default:
            throw new FormatException("Invalid dimension: " + dimension);
    }
}

private boolean seekToNextField(RandomAccessInputStream vsi, long startPointer, 
                               long nextField, int dataSize) throws IOException {
    if (nextField == 0 || tagField.tag == -494804095) {
        if (startPointer + dataSize + 32 < vsi.length() && startPointer + dataSize >= 0) {
            vsi.seek(startPointer + dataSize + 32);
        }
        return false;
    }

    if (startPointer + nextField < vsi.length() && startPointer + nextField >= 0) {
        vsi.seek(startPointer + nextField);
        return true;
    }
    
    return false;
}

// Helper classes
private static class TagContainerHeader {
    final long startPointer;
    final int headerSize;
    final int version;
    final int volumeVersion;
    final long dataFieldOffset;
    final int flags;

    TagContainerHeader(long startPointer, int headerSize, int version, 
                      int volumeVersion, long dataFieldOffset, int flags) {
        this.startPointer = startPointer;
        this.headerSize = headerSize;
        this.version = version;
        this.volumeVersion = volumeVersion;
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