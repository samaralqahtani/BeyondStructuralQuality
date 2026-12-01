protected Commandline setupJavacCommandlineSwitches(Commandline cmd, boolean useDebugLevel) {
    configureMemorySettings(cmd);
    configureWarningsAndDeprecation(cmd);
    configureOutputDirectory(cmd);
    configureClasspathAndSourcepath(cmd);
    configureEncoding(cmd);
    configureDebugSettings(cmd, useDebugLevel);
    configureOptimization(cmd);
    configureDepend(cmd);
    configureVerbose(cmd);
    addCurrentCompilerArgs(cmd);
    return cmd;
}

private void configureMemorySettings(Commandline cmd) {
    String memoryParameterPrefix = assumeJava11() ? "-J-" : "-J-X";
    if (memoryInitialSize != null) {
        handleMemorySetting(cmd, memoryParameterPrefix + "ms" + memoryInitialSize, "memoryInitialSize");
    }
    if (memoryMaximumSize != null) {
        handleMemorySetting(cmd, memoryParameterPrefix + "mx" + memoryMaximumSize, "memoryMaximumSize");
    }
}

private void handleMemorySetting(Commandline cmd, String memorySetting, String settingName) {
    if (!attributes.isForkedJavac()) {
        attributes.log("Since fork is false, ignoring " + settingName + " setting.", Project.MSG_WARN);
    } else {
        cmd.createArgument().setValue(memorySetting);
    }
}

private void configureWarningsAndDeprecation(Commandline cmd) {
    if (attributes.getNowarn()) {
        cmd.createArgument().setValue("-nowarn");
    }
    if (deprecation) {
        cmd.createArgument().setValue("-deprecation");
    }
}

private void configureOutputDirectory(Commandline cmd) {
    if (destDir != null) {
        cmd.createArgument().setValue("-d");
        cmd.createArgument().setFile(destDir);
    }
}

private void configureClasspathAndSourcepath(Commandline cmd) {
    Path classpath = getCompileClasspath();
    Path sourcepath = (compileSourcepath != null) ? compileSourcepath : src;

    cmd.createArgument().setValue("-classpath");

    if (assumeJava11()) {
        configureClasspathForJava11(cmd, classpath, sourcepath);
    } else {
        configureClasspathForModernJava(cmd, classpath, sourcepath);
    }
}

private void configureClasspathForJava11(Commandline cmd, Path classpath, Path sourcepath) {
    Path cp = new Path(project);
    Path bp = getBootClassPath();
    if (bp.size() > 0) {
        cp.append(bp);
    }
    if (extdirs != null) {
        cp.addExtdirs(extdirs);
    }
    cp.append(classpath);
    cp.append(sourcepath);
    cmd.createArgument().setPath(cp);
}

private void configureClasspathForModernJava(Commandline cmd, Path classpath, Path sourcepath) {
    cmd.createArgument().setPath(classpath);
    if (sourcepath.size() > 0) {
        cmd.createArgument().setValue("-sourcepath");
        cmd.createArgument().setPath(sourcepath);
    }
    if (target != null) {
        cmd.createArgument().setValue("-target");
        cmd.createArgument().setValue(target);
    }
    configureBootClasspathAndExtdirs(cmd);
}

private void configureBootClasspathAndExtdirs(Commandline cmd) {
    Path bp = getBootClassPath();
    if (bp.size() > 0) {
        cmd.createArgument().setValue("-bootclasspath");
        cmd.createArgument().setPath(bp);
    }
    if (extdirs != null && extdirs.size() > 0) {
        cmd.createArgument().setValue("-extdirs");
        cmd.createArgument().setPath(extdirs);
    }
}

private void configureEncoding(Commandline cmd) {
    if (encoding != null) {
        cmd.createArgument().setValue("-encoding");
        cmd.createArgument().setValue(encoding);
    }
}

private void configureDebugSettings(Commandline cmd, boolean useDebugLevel) {
    if (debug) {
        if (useDebugLevel && !assumeJava11()) {
            String debugLevel = attributes.getDebugLevel();
            cmd.createArgument().setValue(debugLevel != null ? "-g:" + debugLevel : "-g");
        } else {
            cmd.createArgument().setValue("-g");
        }
    } else if (getNoDebugArgument() != null) {
        cmd.createArgument().setValue(getNoDebugArgument());
    }
}

private void configureOptimization(Commandline cmd) {
    if (optimize) {
        cmd.createArgument().setValue("-O");
    }
}

private void configureDepend(Commandline cmd) {
    if (depend) {
        if (assumeJava11()) {
            cmd.createArgument().setValue("-depend");
        } else if (assumeJava12()) {
            cmd.createArgument().setValue("-Xdepend");
        } else {
            attributes.log("depend attribute is not supported by the modern compiler", Project.MSG_WARN);
        }
    }
}

private void configureVerbose(Commandline cmd) {
    if (verbose) {
        cmd.createArgument().setValue("-verbose");
    }
}