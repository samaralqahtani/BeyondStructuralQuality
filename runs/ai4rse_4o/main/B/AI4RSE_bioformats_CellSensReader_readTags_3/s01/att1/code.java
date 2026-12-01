private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
    try {
        if (!isValidHeader(vsi)) return;

        long fp = vsi.getFilePointer();
        TagHeader header = readHeader(vsi);
        if (!isValidDataFieldOffset(fp, header.dataFieldOffset)) return;

        vsi.seek(fp + header.dataFieldOffset);
        if (vsi.getFilePointer() >= vsi.length()) return;

        LOGGER.debug("Parsing {} tags from {}", header.tagCount, vsi.getFilePointer());
        if (header.tagCount > vsi.length()) return;

        for (int i = 0; i < header.tagCount; i++) {
            if (!isValidTagField(vsi)) break;

            TagField tagField = readTagField(vsi);
            LOGGER.debug("Tag #{}: {}", i, tagField);

            if (!processTagField(vsi, tagField, populateMetadata, tagPrefix)) break;
        }
    } catch (Exception e) {
        LOGGER.debug("Failed to read all tags", e);
    }
}

private boolean isValidHeader(RandomAccessInputStream vsi) throws IOException {
    long fp = vsi.getFilePointer();
    if (fp + 24 >= vsi.length()) return false;
    LOGGER.debug("Reading tag container data from {}", fp);
    return true;
}

private TagHeader readHeader(RandomAccessInputStream vsi) throws IOException {
    int headerSize = vsi.readShort();
    int version = vsi.readShort();
    int volumeVersion = vsi.readInt();
    long dataFieldOffset = vsi.readLong();
    int flags = vsi.readInt();
    vsi.skipBytes(4);

    LOGGER.debug("Header: size={}, version={}, volumeVersion={}, dataFieldOffset={}, flags={}",
            headerSize, version, volumeVersion, dataFieldOffset, flags);

    return new TagHeader(headerSize, version, volumeVersion, dataFieldOffset, flags & 0xfffffff);
}

private boolean isValidDataFieldOffset(long fp, long dataFieldOffset) {
    return fp + dataFieldOffset >= 0;
}

private boolean isValidTagField(RandomAccessInputStream vsi) throws IOException {
    return vsi.getFilePointer() + 16 < vsi.length();
}

private TagField readTagField(RandomAccessInputStream vsi) throws IOException {
    int fieldType = vsi.readInt();
    int tag = vsi.readInt();
    long nextField = vsi.readInt() & 0xffffffffL;
    int dataSize = vsi.readInt();

    return new TagField(fieldType, tag, nextField, dataSize);
}

private boolean processTagField(RandomAccessInputStream vsi, TagField tagField, boolean populateMetadata, String tagPrefix) throws IOException {
    if (tagField.tag < 0) {
        skipInvalidTag(vsi, tagField);
        return false;
    }

    updateMetadataIndex(tagField.tag);
    ensurePyramidsSize();

    if (isExtendedField(tagField)) {
        processExtendedField(vsi, tagField, populateMetadata, tagPrefix);
    } else {
        processInlineData(vsi, tagField, populateMetadata, tagPrefix);
    }

    return seekToNextField(vsi, tagField);
}

private void skipInvalidTag(RandomAccessInputStream vsi, TagField tagField) throws IOException {
    if (!isInlineData(tagField) && tagField.dataSize + vsi.getFilePointer() < vsi.length()) {
        vsi.skipBytes(tagField.dataSize);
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

private boolean isExtendedField(TagField tagField) {
    return (tagField.fieldType & 0x10000000) >> 28 == 1;
}

private void processExtendedField(RandomAccessInputStream vsi, TagField tagField, boolean populateMetadata, String tagPrefix) throws IOException {
    long endPointer = vsi.getFilePointer() + tagField.dataSize;
    while (vsi.getFilePointer() < endPointer && vsi.getFilePointer() < vsi.length()) {
        long start = vsi.getFilePointer();
        readTags(vsi, populateMetadata || inDimensionProperties, getVolumeName(tagField.tag));
        if (start >= vsi.getFilePointer()) break;
    }
}

private void processInlineData(RandomAccessInputStream vsi, TagField tagField, boolean populateMetadata, String tagPrefix) throws IOException {
    String tagName = getTagName(tagField.tag);
    String value = isInlineData(tagField) ? String.valueOf(tagField.dataSize) : readDataValue(vsi, tagField);

    if (metadataIndex >= 0) {
        updatePyramidMetadata(tagField, value);
    }

    if (populateMetadata) {
        storeMetadata(tagPrefix, tagName, value, tagField.tag);
    }
}

private boolean isInlineData(TagField tagField) {
    return (tagField.fieldType & 0x40000000) >> 30 == 1;
}

private String readDataValue(RandomAccessInputStream vsi, TagField tagField) throws IOException {
    if (tagField.dataSize <= 0) return " ";
    switch (tagField.fieldType & 0xffffff) {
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
            return DataTools.stripString(vsi.readString(tagField.dataSize));
        default:
            return " ";
    }
}

private void updatePyramidMetadata(TagField tagField, String value) {
    Pyramid pyramid = pyramids.get(metadataIndex);
    // Update pyramid metadata based on tagField.tag and value
    // (e.g., channel names, dimensions, etc.)
}

private void storeMetadata(String tagPrefix, String tagName, String value, int tag) {
    if (metadataIndex >= 0) {
        addMetaList(tagPrefix + tagName, value, pyramids.get(metadataIndex).originalMetadata);
    } else if (tag != VALUE || !tagPrefix.isEmpty()) {
        addGlobalMetaList(tagPrefix + tagName, value);
    }
}

private boolean seekToNextField(RandomAccessInputStream vsi, TagField tagField) throws IOException {
    long fp = vsi.getFilePointer();
    if (tagField.nextField == 0 || tagField.tag == -494804095) {
        if (fp + tagField.dataSize + 32 < vsi.length() && fp + tagField.dataSize >= 0) {
            vsi.seek(fp + tagField.dataSize + 32);
        }
        return false;
    }

    if (fp + tagField.nextField < vsi.length() && fp + tagField.nextField >= 0) {
        vsi.seek(fp + tagField.nextField);
        return true;
    }
    return false;
}

private static class TagHeader {
    int headerSize, version, volumeVersion, tagCount;
    long dataFieldOffset;

    TagHeader(int headerSize, int version, int volumeVersion, long dataFieldOffset, int tagCount) {
        this.headerSize = headerSize;
        this.version = version;
        this.volumeVersion = volumeVersion;
        this.dataFieldOffset = dataFieldOffset;
        this.tagCount = tagCount;
    }
}

private static class TagField {
    int fieldType, tag, dataSize;
    long nextField;

    TagField(int fieldType, int tag, long nextField, int dataSize) {
        this.fieldType = fieldType;
        this.tag = tag;
        this.nextField = nextField;
        this.dataSize = dataSize;
    }

    @Override
    public String toString() {
        return String.format("fieldType=%d, tag=%d, nextField=%d, dataSize=%d", fieldType, tag, nextField, dataSize);
    }
}