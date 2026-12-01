protected Commandline setupJavacCommandlineSwitches(Commandline cmd,
                                                     boolean useDebugLevel) {
    Path classpath = getCompileClasspath();
    Path sourcepath = compileSourcepath != null ? compileSourcepath : src;

    addMemorySwitch(cmd, memoryInitialSize, "ms", "memoryInitialSize");
    addMemorySwitch(cmd, memoryMaximumSize, "mx", "memoryMaximumSize");
    addGeneralSwitches(cmd);
    addClasspathSwitches(cmd, classpath, sourcepath);
    addEncodingSwitch(cmd);
    addDebugSwitch(cmd, useDebugLevel);
    addOptimizationSwitch(cmd);
    addDependSwitch(cmd);
    addVerboseSwitch(cmd);
    addCurrentCompilerArgs(cmd);

    return cmd;
}

private void addMemorySwitch(Commandline cmd, String size, String option,
                             String settingName) {
    if (size == null) {
        return;
    }

    if (!attributes.isForkedJavac()) {
        attributes.log("Since fork is false, ignoring "
                       + settingName + " setting.", Project.MSG_WARN);
        return;
    }

    String prefix = assumeJava11() ? "-J-" : "-J-X";
    cmd.createArgument().setValue(prefix + option + size);
}

private void addGeneralSwitches(Commandline cmd) {
    if (attributes.getNowarn()) {
        addArgument(cmd, "-nowarn");
    }

    if (deprecation) {
        addArgument(cmd, "-deprecation");
    }

    if (destDir != null) {
        addArgument(cmd, "-d");
        cmd.createArgument().setFile(destDir);
    }
}

private void addClasspathSwitches(Commandline cmd, Path classpath,
                                  Path sourcepath) {
    addArgument(cmd, "-classpath");

    if (assumeJava11()) {
        cmd.createArgument().setPath(
            createJava11Classpath(classpath, sourcepath));
        return;
    }

    cmd.createArgument().setPath(classpath);
    addModernPathSwitches(cmd, sourcepath);
}

private Path createJava11Classpath(Path classpath, Path sourcepath) {
    Path combinedClasspath = new Path(project);
    Path bootClassPath = getBootClassPath();

    if (bootClassPath.size() > 0) {
        combinedClasspath.append(bootClassPath);
    }
    if (extdirs != null) {
        combinedClasspath.addExtdirs(extdirs);
    }

    combinedClasspath.append(classpath);
    combinedClasspath.append(sourcepath);
    return combinedClasspath;
}

private void addModernPathSwitches(Commandline cmd, Path sourcepath) {
    if (sourcepath.size() > 0) {
        addPathArgument(cmd, "-sourcepath", sourcepath);
    }

    if (target != null) {
        addArgument(cmd, "-target");
        addArgument(cmd, target);
    }

    Path bootClassPath = getBootClassPath();
    if (bootClassPath.size() > 0) {
        addPathArgument(cmd, "-bootclasspath", bootClassPath);
    }

    if (extdirs != null && extdirs.size() > 0) {
        addPathArgument(cmd, "-extdirs", extdirs);
    }
}

private void addEncodingSwitch(Commandline cmd) {
    if (encoding != null) {
        addArgument(cmd, "-encoding");
        addArgument(cmd, encoding);
    }
}

private void addDebugSwitch(Commandline cmd, boolean useDebugLevel) {
    if (!debug) {
        String noDebugArgument = getNoDebugArgument();
        if (noDebugArgument != null) {
            addArgument(cmd, noDebugArgument);
        }
        return;
    }

    if (useDebugLevel && !assumeJava11()) {
        String debugLevel = attributes.getDebugLevel();
        addArgument(cmd, debugLevel == null ? "-g" : "-g:" + debugLevel);
    } else {
        addArgument(cmd, "-g");
    }
}

private void addOptimizationSwitch(Commandline cmd) {
    if (optimize) {
        addArgument(cmd, "-O");
    }
}

private void addDependSwitch(Commandline cmd) {
    if (!depend) {
        return;
    }

    if (assumeJava11()) {
        addArgument(cmd, "-depend");
    } else if (assumeJava12()) {
        addArgument(cmd, "-Xdepend");
    } else {
        attributes.log("depend attribute is not supported by the "
                       + "modern compiler", Project.MSG_WARN);
    }
}

private void addVerboseSwitch(Commandline cmd) {
    if (verbose) {
        addArgument(cmd, "-verbose");
    }
}

private void addArgument(Commandline cmd, String value) {
    cmd.createArgument().setValue(value);
}

private void addPathArgument(Commandline cmd, String option, Path path) {
    addArgument(cmd, option);
    cmd.createArgument().setPath(path);
}