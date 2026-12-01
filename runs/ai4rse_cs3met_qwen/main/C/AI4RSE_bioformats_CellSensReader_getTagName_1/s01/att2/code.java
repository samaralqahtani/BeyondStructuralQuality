private String getTagName(int tag) {
    // Group tags by category for better organization
    String tagName = getSlideTagName(tag);
    if (tagName != null) return tagName;
    
    tagName = getCameraTagName(tag);
    if (tagName != null) return tagName;
    
    tagName = getDocumentTagName(tag);
    if (tagName != null) return tagName;
    
    tagName = getDimensionTagName(tag);
    if (tagName != null) return tagName;
    
    tagName = getDisplayTagName(tag);
    if (tagName != null) return tagName;
    
    tagName = getObjectiveTagName(tag);
    if (tagName != null) return tagName;
    
    tagName = getDeviceTagName(tag);
    if (tagName != null) return tagName;
    
    // Handle remaining tags
    switch (tag) {
        case Y_PLANE_DIMENSION_UNIT:
            return "Image plane rectangle unit (Y dimension)";
        case Y_DIMENSION_UNIT:
            return "Y dimension unit";
        case CHANNEL_OVERFLOW:
            return "Channel under/overflow";
        case EXPOSURE_TIME:
            return "Exposure time (microseconds)";
        case CAMERA_GAIN:
            return "Camera gain";
        case CAMERA_OFFSET:
            return "Camera offset";
        case CAMERA_GAMMA:
            return "Gamma";
        case SHARPNESS:
            return "Sharpness";
        case RED_GAIN:
            return "Red channel gain";
        case GREEN_GAIN:
            return "Green channel gain";
        case BLUE_GAIN:
            return "Blue channel gain";
        case RED_OFFSET:
            return "Red channel offset";
        case GREEN_OFFSET:
            return "Green channel offset";
        case BLUE_OFFSET:
            return "Blue channel offset";
        case SHADING_SUB:
            return "Shading sub";
        case SHADING_MUL:
            return "Shading mul";
        case X_BINNING:
            return "Binning (X)";
        case Y_BINNING:
            return "Binning (Y)";
        case CLIPPING:
            return "Clipping";
        case MIRROR_H:
            return "Mirror (horizontal)";
        case MIRROR_V:
            return "Mirror (vertical)";
        case CLIPPING_STATE:
            return "Clipping state";
        case ICC_ENABLED:
            return "ICC enabled";
        case BRIGHTNESS:
            return "Brightness";
        case CONTRAST:
            return "Contrast";
        case CONTRAST_TARGET:
            return "Contrast reference";
        case ACCUMULATION:
            return "Camera accumulation";
        case AVERAGING:
            return "Camera averaging";
        case ISO_SENSITIVITY:
            return "ISO sensitivity";
        case ACCUMULATION_MODE:
            return "Camera accumulation mode";
        case AUTOEXPOSURE:
            return "Autoexposure enabled";
        case EXPOSURE_METERING_MODE:
            return "Autoexposure metering mode";
        case IMAGE_BOUNDARY:
            return "Image size";
        case TILE_SYSTEM:
            return "Tile system";
        case HAS_EXTERNAL_FILE:
            return "External file present";
        case EXTERNAL_DATA_VOLUME:
            return "External file volume";
        case TILE_ORIGIN:
            return "Origin of tile coordinate system";
        case DISPLAY_LIMITS:
            return "Display limits";
        case STACK_DISPLAY_LUT:
            return "Stack display LUT";
        case GAMMA_CORRECTION:
            return "Gamma correction";
        case FRAME_ORIGIN:
            return "Frame origin (plane coordinates)";
        case FRAME_SCALE:
            return "Frame scale (plane coordinates)";
        case DISPLAY_COLOR:
            return "Display color";
        case CREATION_TIME:
            return "Creation time (UTC)";
        case RWC_FRAME_ORIGIN:
            return "Origin";
        case RWC_FRAME_SCALE:
            return "Calibration";
        case RWC_FRAME_UNIT:
            return "Calibration units";
        case STACK_NAME:
            return "Layer";
        case CHANNEL_DIM:
            return "Channel dimension";
        case STACK_TYPE:
            return "Image Type";
        case LIVE_OVERFLOW:
            return "Live overflow";
        case IS_TRANSMISSION:
            return "IS transmission mask";
        case CONTRAST_BRIGHTNESS:
            return "Contrast and brightness";
        case ACQUISITION_PROPERTIES:
            return "Acquisition properties";
        case GRADIENT_LUT:
            return "Gradient LUT";
        case DISPLAY_PROCESSOR_TYPE:
            return "Display processor type";
        case RENDER_OPERATION_ID:
            return "Render operation ID";
        case DISPLAY_STACK_ID:
            return "Displayed stack ID";
        case TRANSPARENCY_ID:
            return "Transparency ID";
        case THIRD_ID:
            return "Display third ID";
        case DISPLAY_VISIBLE:
            return "Display visible";
        case TRANSPARENCY_VALUE:
            return "Transparency value";
        case DISPLAY_LUT:
            return "Display LUT";
        case DISPLAY_STACK_INDEX:
            return "Display stack index";
        case CHANNEL_TRANSPARENCY_VALUE:
            return "Channel transparency value";
        case CHANNEL_VISIBLE:
            return "Channel visible";
        case SELECTED_CHANNELS:
            return "List of selected channels";
        case DISPLAY_GAMMA_CORRECTION:
            return "Display gamma correction";
        case CHANNEL_GAMMA_CORRECTION:
            return "Channel gamma correction";
        case DISPLAY_CONTRAST_BRIGHTNESS:
            return "Display contrast and brightness";
        case CHANNEL_CONTRAST_BRIGHTNESS:
            return "Channel contrast and brightness";
        case ACTIVE_STACK_DIMENSION:
            return "Active stack dimension";
        case SELECTED_FRAMES:
            return "Selected frames";
        case DISPLAYED_LUT_ID:
            return "Displayed LUT ID";
        case HIDDEN_LAYER:
            return "Hidden layer";
        case LAYER_XY_FIXED:
            return "Layer fixed in XY";
        case ACTIVE_LAYER_VECTOR:
            return "Active layer vector";
        case ACTIVE_LAYER_INDEX_VECTOR:
            return "Active layer index vector";
        case CHAINED_LAYERS:
            return "Chained layers";
        case LAYER_SELECTION:
            return "Layer selection";
        case LAYER_SELECTION_INDEX:
            return "Layer selection index";
        case CANVAS_COLOR_1:
            return "Canvas background color 1";
        case CANVAS_COLOR_2:
            return "Canvas background color 2";
        case ORIGINAL_FRAME_RATE:
            return "Original frame rate (ms)";
        case USE_ORIGINAL_FRAME_RATE:
            return "Use original frame rate";
        case ACTIVE_CHANNEL:
            return "Active channel";
        case PLANE_UNIT:
            return "Plane unit";
        case PLANE_ORIGIN_RWC:
            return "Origin";
        case PLANE_SCALE_RWC:
            return "Physical pixel size";
        case MAGNIFICATION:
            return "Original magnification";
        case COARSE_PYRAMID_LEVEL:
            return "Coarse pyramid level";
        case EXTRA_SAMPLES:
            return "Extra samples";
        case DEFAULT_BACKGROUND_COLOR:
            return "Default background color";
        case VERSION_NUMBER:
            return "Version number";
        case CHANNEL_NAME:
            return "Channel name";
        case 268435456:
            return "Units";
        case VALUE:
            return "Value";
        case 175208:
            return "Snapshot Count";
        case 175209:
            return "Scanning Time (seconds)";
        case 124000:
            return "Aperture Max Mode";
        default:
            LOGGER.debug("Unhandled tag {}", tag);
            return null;
    }
}

private String getSlideTagName(int tag) {
    switch (tag) {
        case SLIDE_SPECIMEN:
            return "Specimen";
        case SLIDE_TISSUE:
            return "Tissue";
        case SLIDE_PREPARATION:
            return "Preparation";
        case SLIDE_STAINING:
            return "Staining";
        case SLIDE_INFO:
            return "Slide Info";
        case SLIDE_NAME:
            return "Slide Name";
        case 120635:
            return "Slide Bar Code";
        case 120638:
            return "Tray No.";
        case 120637:
            return "Slide No.";
        default:
            return null;
    }
}

private String getCameraTagName(int tag) {
    switch (tag) {
        case EXPOSURE_TIME:
            return "Exposure time (microseconds)";
        case CAMERA_GAIN:
            return "Camera gain";
        case CAMERA_OFFSET:
            return "Camera offset";
        case CAMERA_GAMMA:
            return "Gamma";
        case SHARPNESS:
            return "Sharpness";
        case RED_GAIN:
            return "Red channel gain";
        case GREEN_GAIN:
            return "Green channel gain";
        case BLUE_GAIN:
            return "Blue channel gain";
        case RED_OFFSET:
            return "Red channel offset";
        case GREEN_OFFSET:
            return "Green channel offset";
        case BLUE_OFFSET:
            return "Blue channel offset";
        case SHADING_SUB:
            return "Shading sub";
        case SHADING_MUL:
            return "Shading mul";
        case X_BINNING:
            return "Binning (X)";
        case Y_BINNING:
            return "Binning (Y)";
        case BIT_DEPTH:
            return "Camera Actual Bit Depth";
        case FRAME_SIZE:
            return "Camera Maximum Frame Size";
        case HDRI_ON:
            return "Camera HDRI Enabled";
        case HDRI_FRAMES:
            return "Camera Images per HDRI image";
        case HDRI_EXPOSURE_RANGE:
            return "Camera HDRI Exposure Ratio";
        case HDRI_MAP_MODE:
            return "Camera HDRI Mapping Mode";
        case CUSTOM_GRAYSCALE:
            return "Camera Custom Grayscale Value";
        case SATURATION:
            return "Camera Saturation";
        case WB_PRESET_ID:
            return "Camera White Balance Preset ID";
        case WB_PRESET_NAME:
            return "Camera White Balance Preset Name";
        case WB_MODE:
            return "Camera White Balance Mode";
        case CCD_SENSITIVITY:
            return "Camera CCD Sensitivity";
        case ENHANCED_DYNAMIC_RANGE:
            return "Camera Enhanced Dynamic Range";
        case PIXEL_CLOCK:
            return "Camera Pixel Clock (MHz)";
        case COLORSPACE:
            return "Camera Colorspace";
        case COOLING_ON:
            return "Camera Cooling Enabled";
        case FAN_SPEED:
            return "Camera Cooling Fan Speed";
        case TEMPERATURE_TARGET:
            return "Camera Cooling Temperature Target";
        case GAIN_UNIT:
            return "Camera Gain Unit";
        case EM_GAIN:
            return "Camera EM Gain";
        case PHOTON_IMAGING_MODE:
            return "Camera Photon Imaging Mode";
        case FRAME_TRANSFER:
            return "Camera Frame Transfer Enabled";
        case ANDOR_SHIFT_SPEED:
            return "Camera iXon Shift Speed";
        case VCLOCK_AMPLITUDE:
            return "Camera Vertical Clock Amplitude";
        case SPURIOUS_NOISE_REMOVAL:
            return "Camera Spurious Noise Removal Enabled";
        case SIGNAL_OUTPUT:
            return "Camera Signal Output";
        case BASELINE_OFFSET_CLAMP:
            return "Camera Baseline Offset Clamp";
        case DP80_FRAME_CENTERING:
            return "Camera DP80 Frame Centering";
        case HOT_PIXEL_CORRECTION:
            return "Camera Hot Pixel Correction Enabled";
        case NOISE_REDUCTION:
            return "Camera Noise Reduction";
        case WIDER:
            return "Camera WiDER";
        case PHOTOBLEACHING:
            return "Camera Photobleaching Enabled";
        case PREAMP_GAIN_VALUE:
            return "Camera Preamp Gain";
        case WIDER_ENABLED:
            return "Camera WiDER Enabled";
        default:
            return null;
    }
}

private String getDocumentTagName(int tag) {
    switch (tag) {
        case DOCUMENT_NAME:
            return "Document Name";
        case DOCUMENT_NOTE:
            return "Document Note";
        case DOCUMENT_TIME:
            return "Document Creation Time";
        case DOCUMENT_AUTHOR:
            return "Document Author";
        case DOCUMENT_COMPANY:
            return "Document Company";
        case DOCUMENT_CREATOR_NAME:
            return "Document creator name";
        case DOCUMENT_CREATOR_MAJOR_VERSION:
            return "Document creator major version";
        case DOCUMENT_CREATOR_MINOR_VERSION:
            return "Document creator minor version";
        case DOCUMENT_CREATOR_SUB_VERSION:
            return "Document creator sub version";
        case DOCUMENT_CREATOR_BUILD_NUMBER:
            return "Product Build Number";
        case DOCUMENT_CREATOR_PACKAGE:
            return "Document creator package";
        case DOCUMENT_PRODUCT:
            return "Document product";
        case DOCUMENT_PRODUCT_NAME:
            return "Document product name";
        case DOCUMENT_PRODUCT_VERSION:
            return "Document product version";
        case DOCUMENT_TYPE_HINT:
            return "Document type hint";
        case DOCUMENT_THUMB:
            return "Document thumbnail";
        case 34:
            return "Product Name";
        case 35:
            return "Product Version";
        default:
            return null;
    }
}

private String getDimensionTagName(int tag) {
    switch (tag) {
        case Z_START:
            return "Z stack start";
        case Z_INCREMENT:
            return "Z stack increment";
        case Z_VALUE:
            return "Z position";
        case TIME_START:
            return "Timelapse start";
        case TIME_INCREMENT:
            return "Timelapse increment";
        case TIME_VALUE:
            return "Timestamp";
        case LAMBDA_START:
            return "Lambda start";
        case LAMBDA_INCREMENT:
            return "Lambda increment";
        case LAMBDA_VALUE:
            return "Lambda value";
        case DIMENSION_NAME:
            return "Dimension name";
        case DIMENSION_MEANING:
            return "Dimension description";
        case DIMENSION_START_ID:
            return "Dimension start ID";
        case DIMENSION_INCREMENT_ID:
            return "Dimension increment ID";
        case DIMENSION_VALUE_ID:
            return "Dimension value ID";
        default:
            return null;
    }
}

private String getDisplayTagName(int tag) {
    switch (tag) {
        case DISPLAY_LIMITS:
            return "Display limits";
        case STACK_DISPLAY_LUT:
            return "Stack display LUT";
        case GAMMA_CORRECTION:
            return "Gamma correction";
        case DISPLAY_COLOR:
            return "Display color";
        case DISPLAY_PROCESSOR_TYPE:
            return "Display processor type";
        case RENDER_OPERATION_ID:
            return "Render operation ID";
        case DISPLAY_STACK_ID:
            return "Displayed stack ID";
        case TRANSPARENCY_ID:
            return "Transparency ID";
        case THIRD_ID:
            return "Display third ID";
        case DISPLAY_VISIBLE:
            return "Display visible";
        case TRANSPARENCY_VALUE:
            return "Transparency value";
        case DISPLAY_LUT:
            return "Display LUT";
        case DISPLAY_STACK_INDEX:
            return "Display stack index";
        case CHANNEL_TRANSPARENCY_VALUE:
            return "Channel transparency value";
        case CHANNEL_VISIBLE:
            return "Channel visible";
        case SELECTED_CHANNELS:
            return "List of selected channels";
        case DISPLAY_GAMMA_CORRECTION:
            return "Display gamma correction";
        case CHANNEL_GAMMA_CORRECTION:
            return "Channel gamma correction";
        case DISPLAY_CONTRAST_BRIGHTNESS:
            return "Display contrast and brightness";
        case CHANNEL_CONTRAST_BRIGHTNESS:
            return "Channel contrast and brightness";
        case ACTIVE_STACK_DIMENSION:
            return "Active stack dimension";
        case SELECTED_FRAMES:
            return "Selected frames";
        case DISPLAYED_LUT_ID:
            return "Displayed LUT ID";
        case HIDDEN_LAYER:
            return "Hidden layer";
        case LAYER_XY_FIXED:
            return "Layer fixed in XY";
        case ACTIVE_LAYER_VECTOR:
            return "Active layer vector";
        case ACTIVE_LAYER_INDEX_VECTOR:
            return "Active layer index vector";
        case CHAINED_LAYERS:
            return "Chained layers";
        case LAYER_SELECTION:
            return "Layer selection";
        case LAYER_SELECTION_INDEX:
            return "Layer selection index";
        case CANVAS_COLOR_1:
            return "Canvas background color 1";
        case CANVAS_COLOR_2:
            return "Canvas background color 2";
        case ORIGINAL_FRAME_RATE:
            return "Original frame rate (ms)";
        case USE_ORIGINAL_FRAME_RATE:
            return "Use original frame rate";
        case ACTIVE_CHANNEL:
            return "Active channel";
        default:
            return null;
    }
}

private String getObjectiveTagName(int tag) {
    switch (tag) {
        case OBJECTIVE_MAG:
            return "Magnification";
        case NUMERICAL_APERTURE:
            return "Numerical Aperture";
        case WORKING_DISTANCE:
            return "Objective Working Distance";
        case OBJECTIVE_NAME:
            return "Objective Name";
        case OBJECTIVE_TYPE:
            return "Objective Type";
        case 120065:
            return "Objective Description";
        case 120066:
            return "Objective Subtype";
        case 120069:
            return "Brightness Correction";
        case 120070:
            return "Objective Lens";
        case 120075:
            return "Objective X Shift";
        case 120076:
            return "Objective Y Shift";
        case 120077:
            return "Objective Z Shift";
        case 120078:
            return "Objective Gear Setting";
        case REFRACTIVE_INDEX:
            return "Objective Refractive Index";
        default:
            return null;
    }
}

private String getDeviceTagName(int tag) {
    switch (tag) {
        case DEVICE_NAME:
            return "Device Name";
        case 120001:
            return "Device Position";
        case 120050:
            return "TV Adapter Magnification";
        case 120117:
            return "Device Type";
        case DEVICE_ID:
            return "Device Unit ID";
        case DEVICE_SUBTYPE:
            return "Device Subtype";
        case 120132:
            return "Device Model";
        case DEVICE_MANUFACTURER:
            return "Device Manufacturer";
        case 121102:
            return "Stage Insert Position";
        case 121131:
            return "Laser/Lamp Intensity";
        case 120210:
            return "Device Configuration Position";
        case 120211:
            return "Device Configuration Index";
        default:
            return null;
    }
}