protected Commandline setupJavacCommandlineSwitches(Commandline cmd,
                                                    boolean useDebugLevel) {
    Path classpath = getCompileClasspath();
    Path sourcepath = getSourcepath();
    boolean java11 = assumeJava11();

    addMemorySettings(cmd, java11);
    addGeneralCompilerOptions(cmd);
    addClasspathOptions(cmd, classpath, sourcepath, java11);
    addEncodingOption(cmd);
    addDebugOption(cmd, useDebugLevel, java11);
    addOptimizationOption(cmd);
    addDependencyOption(cmd, java11);
    addVerboseOption(cmd);
    addCurrentCompilerArgs(cmd);

    return cmd;
}

private Path getSourcepath() {
    return compileSourcepath == null ? src : compileSourcepath;
}

private void addMemorySettings(Commandline cmd, boolean java11) {
    String prefix = java11 ? "-J-" : "-J-X";
    addMemorySetting(cmd, memoryInitialSize, "memoryInitialSize",
                     prefix + "ms");
    addMemorySetting(cmd, memoryMaximumSize, "memoryMaximumSize",
                     prefix + "mx");
}

private void addMemorySetting(Commandline cmd, String size,
                              String settingName, String argumentPrefix) {
    if (size == null) {
        return;
    }

    if (attributes.isForkedJavac()) {
        addArgument(cmd, argumentPrefix + size);
    } else {
        attributes.log("Since fork is false, ignoring "
                       + settingName + " setting.", Project.MSG_WARN);
    }
}

private void addGeneralCompilerOptions(Commandline cmd) {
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

private void addClasspathOptions(Commandline cmd, Path classpath,
                                 Path sourcepath, boolean java11) {
    addArgument(cmd, "-classpath");

    if (java11) {
        cmd.createArgument().setPath(
            createJava11Classpath(classpath, sourcepath));
        return;
    }

    cmd.createArgument().setPath(classpath);
    addSourcepathOption(cmd, sourcepath);
    addTargetOption(cmd);
    addBootclasspathOption(cmd);
    addExtdirsOption(cmd);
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

private void addSourcepathOption(Commandline cmd, Path sourcepath) {
    if (sourcepath.size() > 0) {
        addPathOption(cmd, "-sourcepath", sourcepath);
    }
}

private void addTargetOption(Commandline cmd) {
    if (target != null) {
        addValueOption(cmd, "-target", target);
    }
}

private void addBootclasspathOption(Commandline cmd) {
    Path bootClassPath = getBootClassPath();
    if (bootClassPath.size() > 0) {
        addPathOption(cmd, "-bootclasspath", bootClassPath);
    }
}

private void addExtdirsOption(Commandline cmd) {
    if (extdirs != null && extdirs.size() > 0) {
        addPathOption(cmd, "-extdirs", extdirs);
    }
}

private void addEncodingOption(Commandline cmd) {
    if (encoding != null) {
        addValueOption(cmd, "-encoding", encoding);
    }
}

private void addDebugOption(Commandline cmd, boolean useDebugLevel,
                            boolean java11) {
    if (!debug) {
        String noDebugArgument = getNoDebugArgument();
        if (noDebugArgument != null) {
            addArgument(cmd, noDebugArgument);
        }
        return;
    }

    if (useDebugLevel && !java11) {
        String debugLevel = attributes.getDebugLevel();
        addArgument(cmd, debugLevel == null ? "-g" : "-g:" + debugLevel);
    } else {
        addArgument(cmd, "-g");
    }
}

private void addOptimizationOption(Commandline cmd) {
    if (optimize) {
        addArgument(cmd, "-O");
    }
}

private void addDependencyOption(Commandline cmd, boolean java11) {
    if (!depend) {
        return;
    }

    if (java11) {
        addArgument(cmd, "-depend");
    } else if (assumeJava12()) {
        addArgument(cmd, "-Xdepend");
    } else {
        attributes.log("depend attribute is not supported by the "
                       + "modern compiler", Project.MSG_WARN);
    }
}

private void addVerboseOption(Commandline cmd) {
    if (verbose) {
        addArgument(cmd, "-verbose");
    }
}

private void addArgument(Commandline cmd, String value) {
    cmd.createArgument().setValue(value);
}

private void addValueOption(Commandline cmd, String option, String value) {
    addArgument(cmd, option);
    addArgument(cmd, value);
}

private void addPathOption(Commandline cmd, String option, Path path) {
    addArgument(cmd, option);
    cmd.createArgument().setPath(path);
}