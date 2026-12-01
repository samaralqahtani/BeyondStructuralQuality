private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
    try {
        TagContainerHeader header = readTagContainerHeader(vsi);
        if (header == null) return;

        int tagCount = header.flags & 0xfffffff;
        if (shouldSkipTagProcessing(header, tagCount, vsi)) return;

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

private boolean shouldSkipTagProcessing(TagContainerHeader header, int tagCount, RandomAccessInputStream vsi) {
    return header.fp + header.dataFieldOffset < 0 || tagCount > vsi.length();
}

private void processTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix, 
                        int tagCount, long containerStartPos) throws IOException {
    for (int i = 0; i < tagCount; i++) {
        if (vsi.getFilePointer() + 16 >= vsi.length()) {
            break;
        }

        TagField field = readTagField(vsi, i);
        if (field == null) continue;

        updateMetadataIndex(field.tag);
        
        while (metadataIndex >= pyramids.size()) {
            pyramids.add(new Pyramid());
        }

        if (field.extendedField && field.realType == NEW_VOLUME_HEADER) {
            handleExtendedNewVolumeHeader(vsi, populateMetadata, field, tagPrefix, containerStartPos);
        } else if (field.extendedField && (field.realType == PROPERTY_SET_VOLUME || 
                   field.realType == NEW_MDIM_VOLUME_HEADER)) {
            handleExtendedPropertySetVolume(vsi, field, tagPrefix);
        } else {
            processRegularTag(vsi, populateMetadata, tagPrefix, field, containerStartPos);
        }

        if (shouldStopProcessing(field.nextField, containerStartPos, field.dataSize, vsi)) {
            return;
        }

        if (containerStartPos + field.nextField < vsi.length() && 
            containerStartPos + field.nextField >= 0) {
            vsi.seek(containerStartPos + field.nextField);
        } else {
            break;
        }
    }
}

private TagField readTagField(RandomAccessInputStream vsi, int index) throws IOException {
    int fieldType = vsi.readInt();
    int tag = vsi.readInt();
    long nextField = vsi.readInt() & 0xffffffffL;
    int dataSize = vsi.readInt();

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

    LOGGER.debug("  tag #{}: fieldType={}, tag={}, nextField={}, dataSize={}",
        new Object[]{index, fieldType, tag, nextField, dataSize});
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

    return new TagField(fieldType, tag, nextField, dataSize, extraTag, extendedField, 
                       inlineData, array, newVolume, realType, secondTag);
}

private void updateMetadataIndex(int tag) {
    if (tag == EXTERNAL_FILE_PROPERTIES && previousTag == IMAGE_FRAME_VOLUME) {
        metadataIndex++;
    } else if (tag == DOCUMENT_PROPERTIES || tag == SLIDE_PROPERTIES) {
        metadataIndex = -1;
    }
    previousTag = tag;
}

private void handleExtendedNewVolumeHeader(RandomAccessInputStream vsi, boolean populateMetadata, 
                                          TagField field, String tagPrefix, long containerStartPos) 
                                          throws IOException {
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

private void handleExtendedPropertySetVolume(RandomAccessInputStream vsi, TagField field, String tagPrefix) 
                                             throws IOException {
    long start = vsi.getFilePointer();
    String tagName = field.realType == NEW_MDIM_VOLUME_HEADER ? getVolumeName(field.tag) : tagPrefix;
    
    if (tagName.isEmpty() && field.realType == NEW_MDIM_VOLUME_HEADER) {
        tagName = getTagNameForEmptyVolume(field.tag);
    }
    
    readTags(vsi, field.tag != 2037, tagName);
}

private String getTagNameForEmptyVolume(int tag) {
    switch (tag) {
        case Z_START: return "Z start position";
        case Z_INCREMENT: return "Z increment";
        case Z_VALUE: return "Z value";
        default: return "";
    }
}

private void processRegularTag(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix, 
                               TagField field, long containerStartPos) throws IOException {
    String tagName = getTagName(field.tag);
    String value = field.inlineData ? String.valueOf(field.dataSize) : " ";
    Pyramid pyramid = metadataIndex < 0 ? null : pyramids.get(metadataIndex);
    String storedValue = null;

    if (!field.inlineData && field.dataSize > 0) {
        value = readTagValue(vsi, field.realType, field.dataSize, field.tag, pyramid);
        storedValue = value;
    }

    if (metadataIndex >= 0) {
        updatePyramidFromTag(field.tag, value, pyramid);
    }

    if (field.tag == DOCUMENT_TIME || field.tag == CREATION_TIME) {
        value = DateTools.convertDate(Long.parseLong(value) * 1000, DateTools.UNIX);
    }

    if (field.tag == HAS_EXTERNAL_FILE) {
        expectETS = Integer.parseInt(value) == 1;
    }

    if (tagName != null && populateMetadata) {
        storeMetadataValue(tagPrefix, tagName, value, field.tag);
        updateCounts(tagPrefix, tagName);
    }

    if (inDimensionProperties) {
        updateDimensionOrdering(field, storedValue);
    }
}

private String readTagValue(RandomAccessInputStream vsi, int realType, int dataSize, int tag, Pyramid pyramid) 
                           throws IOException {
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
            return readTextValue(vsi, dataSize, tag, pyramid);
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
            return readIntegerArrayValue(vsi, dataSize, tag, pyramid);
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
            return readDoubleArrayValue(vsi, dataSize, tag, tagPrefix);
        case RGB:
            return readRGBValue(vsi);
        case BGR:
            return readBGRValue(vsi);
        default:
            return " ";
    }
}

private String readTextValue(RandomAccessInputStream vsi, int dataSize, int tag, Pyramid pyramid) 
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
    
    String value = sb.toString();
    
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
    
    return value;
}

private String readDoubleArrayValue(RandomAccessInputStream vsi, int dataSize, int tag, String tagPrefix) 
                                   throws IOException {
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
    
    String value = sb.toString();
    
    if (tag == RWC_FRAME_SCALE) {
        updatePyramidScale(pyramids.get(metadataIndex), doubleValues);
    } else if (tag == RWC_FRAME_ORIGIN) {
        updatePyramidOrigin(pyramids.get(metadataIndex), doubleValues);
    } else if (tag == VALUE && "Calibration Function ".equals(tagPrefix) && 
               nDoubleValues >= 4 && (nDoubleValues % 2) == 0) {
        processCalibrationFunction(doubleValues, nDoubleValues);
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

private void updatePyramidFromTag(int tag, String value, Pyramid pyramid) {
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
                updateExposureTime(value, pyramid, tagPrefix);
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
                updateValueTag(value, pyramid);
                break;
        }
    } catch (NumberFormatException e) {
        LOGGER.debug("Could not parse tag " + tag, e);
    }
}

private void updateExposureTime(String value, Pyramid pyramid, String tagPrefix) {
    if (tagPrefix.length() == 0) {
        pyramid.exposureTimes.add(Long.parseLong(value));
    } else {
        pyramid.defaultExposureTime = Long.parseLong(value);
        pyramid.otherExposureTimes.add(pyramid.defaultExposureTime);
    }
}

private void updateValueTag(String value, Pyramid pyramid) {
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

private void storeMetadataValue(String tagPrefix, String tagName, String value, int tag) {
    if (metadataIndex >= 0) {
        addMetaList(tagPrefix + tagName, value, pyramids.get(metadataIndex).originalMetadata);
    } else if (tag != VALUE || tagPrefix.length() > 0) {
        addGlobalMetaList(tagPrefix + tagName, value);
    }
}

private void updateCounts(String tagPrefix, String tagName) {
    String fullName = tagPrefix + tagName;
    if ("Channel Wavelength Value".equals(fullName)) {
        channelCount++;
    } else if ("Z valueValue".equals(fullName)) {
        zCount++;
    }
}

private boolean shouldStopProcessing(long nextField, long containerStartPos, int dataSize, 
                                   RandomAccessInputStream vsi) {
    return nextField == 0 || tag == -494804095 || 
           (containerStartPos + dataSize + 32 < vsi.length() && containerStartPos + dataSize >= 0);
}

private void updateDimensionOrdering(TagField field, String storedValue) {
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
        updateDimensionMeaning(p, storedValue);
    }
}

private void updateDimensionMeaning(Pyramid p, String storedValue) {
    int dimension = -1;
    try {
        dimension = Integer.parseInt(storedValue);
    } catch (NumberFormatException e) {
        // Ignore parsing error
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
    }
}

// Helper classes to encapsulate data structures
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

private static class TagField {
    final int fieldType;
    final int tag;
    final long nextField;
    final int dataSize;
    final boolean extraTag;
    final boolean extendedField;
    final boolean inlineData;
    final boolean array;
    final boolean newVolume;
    final int realType;
    final int secondTag;

    TagField(int fieldType, int tag, long nextField, int dataSize, boolean extraTag, 
             boolean extendedField, boolean inlineData, boolean array, boolean newVolume, 
             int realType, int secondTag) {
        this.fieldType = fieldType;
        this.tag = tag;
        this.nextField = nextField;
        this.dataSize = dataSize;
        this.extraTag = extraTag;
        this.extendedField = extendedField;
        this.inlineData = inlineData;
        this.array = array;
        this.newVolume = newVolume;
        this.realType = realType;
        this.secondTag = secondTag;
    }
}