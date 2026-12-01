private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
    try {
        if (!isValidHeader(vsi)) return;

        long filePointer = vsi.getFilePointer();
        TagHeader header = readHeader(vsi);

        if (!isValidDataFieldOffset(filePointer, header.dataFieldOffset, vsi)) return;

        vsi.seek(filePointer + header.dataFieldOffset);
        if (!isValidFilePointer(vsi)) return;

        LOGGER.debug("Parsing {} tags from {}", header.tagCount, vsi.getFilePointer());
        if (header.tagCount > vsi.length()) return;

        for (int i = 0; i < header.tagCount; i++) {
            if (!canReadNextTag(vsi)) break;

            TagData tagData = readTagData(vsi);
            LOGGER.debug("Tag #{}: {}", i, tagData);

            if (!processTag(vsi, tagData, populateMetadata, tagPrefix)) return;
        }
    } catch (Exception e) {
        LOGGER.debug("Failed to read all tags", e);
    }
}

private boolean isValidHeader(RandomAccessInputStream vsi) throws IOException {
    long filePointer = vsi.getFilePointer();
    if (filePointer + 24 >= vsi.length()) return false;
    LOGGER.debug("Reading tag container data from {}", filePointer);
    return true;
}

private TagHeader readHeader(RandomAccessInputStream vsi) throws IOException {
    int headerSize = vsi.readShort();
    int version = vsi.readShort();
    int volumeVersion = vsi.readInt();
    long dataFieldOffset = vsi.readLong();
    int flags = vsi.readInt();
    vsi.skipBytes(4);

    LOGGER.debug("HeaderSize = {}, Version = {}, VolumeVersion = {}, DataFieldOffset = {}, Flags = {}",
            headerSize, version, volumeVersion, dataFieldOffset, flags);

    int tagCount = flags & 0xFFFFFFF;
    return new TagHeader(headerSize, version, volumeVersion, dataFieldOffset, tagCount);
}

private boolean isValidDataFieldOffset(long filePointer, long dataFieldOffset, RandomAccessInputStream vsi) {
    return filePointer + dataFieldOffset >= 0 && filePointer + dataFieldOffset < vsi.length();
}

private boolean isValidFilePointer(RandomAccessInputStream vsi) throws IOException {
    return vsi.getFilePointer() < vsi.length();
}

private boolean canReadNextTag(RandomAccessInputStream vsi) throws IOException {
    return vsi.getFilePointer() + 16 < vsi.length();
}

private TagData readTagData(RandomAccessInputStream vsi) throws IOException {
    int fieldType = vsi.readInt();
    int tag = vsi.readInt();
    long nextField = vsi.readInt() & 0xFFFFFFFFL;
    int dataSize = vsi.readInt();
    int secondTag = isExtraTag(fieldType) ? vsi.readInt() : -1;

    return new TagData(fieldType, tag, nextField, dataSize, secondTag);
}

private boolean isExtraTag(int fieldType) {
    return ((fieldType & 0x8000000) >> 27) == 1;
}

private boolean processTag(RandomAccessInputStream vsi, TagData tagData, boolean populateMetadata, String tagPrefix) throws IOException {
    if (tagData.tag < 0) {
        skipInvalidTag(vsi, tagData);
        return false;
    }

    updateMetadataIndex(tagData.tag);
    ensurePyramidsSize();

    if (isExtendedField(tagData.fieldType)) {
        processExtendedField(vsi, tagData, populateMetadata, tagPrefix);
    } else {
        processStandardField(vsi, tagData, populateMetadata, tagPrefix);
    }

    return seekToNextField(vsi, tagData);
}

private void skipInvalidTag(RandomAccessInputStream vsi, TagData tagData) throws IOException {
    if (!isInlineData(tagData.fieldType) && tagData.dataSize + vsi.getFilePointer() < vsi.length()) {
        vsi.skipBytes(tagData.dataSize);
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

private void ensurePyramidsSize() {
    while (metadataIndex >= pyramids.size()) {
        pyramids.add(new Pyramid());
    }
}

private boolean isExtendedField(int fieldType) {
    return ((fieldType & 0x10000000) >> 28) == 1;
}

private void processExtendedField(RandomAccessInputStream vsi, TagData tagData, boolean populateMetadata, String tagPrefix) throws IOException {
    if (tagData.realType == NEW_VOLUME_HEADER) {
        processNewVolumeHeader(vsi, tagData, populateMetadata);
    } else if (tagData.realType == PROPERTY_SET_VOLUME || tagData.realType == NEW_MDIM_VOLUME_HEADER) {
        processPropertySetVolume(vsi, tagData, tagPrefix);
    }
}

private void processNewVolumeHeader(RandomAccessInputStream vsi, TagData tagData, boolean populateMetadata) throws IOException {
    if (tagData.tag == DIMENSION_DESCRIPTION_VOLUME) {
        dimensionTag = tagData.secondTag;
        inDimensionProperties = true;
    }

    long endPointer = vsi.getFilePointer() + tagData.dataSize;
    while (vsi.getFilePointer() < endPointer && vsi.getFilePointer() < vsi.length()) {
        long start = vsi.getFilePointer();
        readTags(vsi, populateMetadata || inDimensionProperties, getVolumeName(tagData.tag));
        long end = vsi.getFilePointer();
        if (start >= end) break;
    }

    if (tagData.tag == DIMENSION_DESCRIPTION_VOLUME) {
        inDimensionProperties = false;
        foundChannelTag = false;
    }
}

private void processPropertySetVolume(RandomAccessInputStream vsi, TagData tagData, String tagPrefix) throws IOException {
    String tagName = (tagData.realType == NEW_MDIM_VOLUME_HEADER) ? getVolumeName(tagData.tag) : tagPrefix;
    if (tagName.isEmpty() && tagData.realType == NEW_MDIM_VOLUME_HEADER) {
        tagName = getSpecialTagName(tagData.tag);
    }
    readTags(vsi, tagData.tag != 2037, tagName);
}

private String getSpecialTagName(int tag) {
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

private void processStandardField(RandomAccessInputStream vsi, TagData tagData, boolean populateMetadata, String tagPrefix) throws IOException {
    String tagName = getTagName(tagData.tag);
    String value = readFieldValue(vsi, tagData);

    if (metadataIndex >= 0) {
        updatePyramidMetadata(tagData, value);
    }

    if (populateMetadata) {
        storeMetadata(tagPrefix, tagName, value, tagData.tag);
    }
}

private String readFieldValue(RandomAccessInputStream vsi, TagData tagData) throws IOException {
    if (isInlineData(tagData.fieldType)) {
        return String.valueOf(tagData.dataSize);
    }

    if (tagData.dataSize > 0) {
        return readDataValue(vsi, tagData.realType, tagData.dataSize);
    }

    return " ";
}

private boolean isInlineData(int fieldType) {
    return ((fieldType & 0x40000000) >> 30) == 1;
}

private String readDataValue(RandomAccessInputStream vsi, int realType, int dataSize) throws IOException {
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
            return DataTools.stripString(vsi.readString(dataSize));
        default:
            return readComplexDataValue(vsi, realType, dataSize);
    }
}

private String readComplexDataValue(RandomAccessInputStream vsi, int realType, int dataSize) throws IOException {
    // Handle complex data types (arrays, RGB, etc.)
    StringBuilder sb = new StringBuilder();
    if (realType == RGB || realType == BGR) {
        int[] colors = new int[3];
        for (int i = 0; i < 3; i++) {
            colors[i] = vsi.read();
        }
        sb.append("red = ").append(colors[realType == BGR ? 2 : 0])
          .append(", green = ").append(colors[1])
          .append(", blue = ").append(colors[realType == BGR ? 0 : 2]);
    }
    return sb.toString();
}

private void updatePyramidMetadata(TagData tagData, String value) {
    Pyramid pyramid = pyramids.get(metadataIndex);
    // Update pyramid metadata based on tagData and value
    // Implementation omitted for brevity
}

private void storeMetadata(String tagPrefix, String tagName, String value, int tag) {
    if (metadataIndex >= 0) {
        addMetaList(tagPrefix + tagName, value, pyramids.get(metadataIndex).originalMetadata);
    } else if (tag != VALUE || !tagPrefix.isEmpty()) {
        addGlobalMetaList(tagPrefix + tagName, value);
    }
}

private boolean seekToNextField(RandomAccessInputStream vsi, TagData tagData) throws IOException {
    if (tagData.nextField == 0 || tagData.tag == -494804095) {
        long nextPointer = vsi.getFilePointer() + tagData.dataSize + 32;
        if (nextPointer < vsi.length() && nextPointer >= 0) {
            vsi.seek(nextPointer);
        }
        return false;
    }

    long nextFieldPointer = vsi.getFilePointer() + tagData.nextField;
    if (nextFieldPointer < vsi.length() && nextFieldPointer >= 0) {
        vsi.seek(nextFieldPointer);
        return true;
    }

    return false;
}

private static class TagHeader {
    int headerSize;
    int version;
    int volumeVersion;
    long dataFieldOffset;
    int tagCount;

    TagHeader(int headerSize, int version, int volumeVersion, long dataFieldOffset, int tagCount) {
        this.headerSize = headerSize;
        this.version = version;
        this.volumeVersion = volumeVersion;
        this.dataFieldOffset = dataFieldOffset;
        this.tagCount = tagCount;
    }
}

private static class TagData {
    int fieldType;
    int tag;
    long nextField;
    int dataSize;
    int secondTag;

    TagData(int fieldType, int tag, long nextField, int dataSize, int secondTag) {
        this.fieldType = fieldType;
        this.tag = tag;
        this.nextField = nextField;
        this.dataSize = dataSize;
        this.secondTag = secondTag;
    }

    int getRealType() {
        return fieldType & 0xFFFFFF;
    }

    @Override
    public String toString() {
        return String.format("FieldType=%d, Tag=%d, NextField=%d, DataSize=%d, SecondTag=%d",
                fieldType, tag, nextField, dataSize, secondTag);
    }
}