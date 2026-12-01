protected Commandline setupJavacCommandlineSwitches(Commandline cmd,
                                                     boolean useDebugLevel) {
    boolean java11 = assumeJava11();
    Path sourcepath = compileSourcepath != null ? compileSourcepath : src;

    addMemoryArguments(cmd, java11);
    addGeneralArguments(cmd);
    addClasspathArguments(cmd, getCompileClasspath(), sourcepath, java11);
    addEncodingArgument(cmd);
    addDebugArgument(cmd, useDebugLevel, java11);
    addOptimizationArgument(cmd);
    addDependencyArgument(cmd, java11);

    if (verbose) {
        addArgument(cmd, "-verbose");
    }

    addCurrentCompilerArgs(cmd);
    return cmd;
}

private void addMemoryArguments(Commandline cmd, boolean java11) {
    String prefix = java11 ? "-J-" : "-J-X";
    addMemoryArgument(cmd, prefix, "ms", memoryInitialSize,
                      "memoryInitialSize");
    addMemoryArgument(cmd, prefix, "mx", memoryMaximumSize,
                      "memoryMaximumSize");
}

private void addMemoryArgument(Commandline cmd, String prefix, String option,
                               String value, String settingName) {
    if (value == null) {
        return;
    }

    if (!attributes.isForkedJavac()) {
        attributes.log("Since fork is false, ignoring "
                       + settingName + " setting.", Project.MSG_WARN);
        return;
    }

    addArgument(cmd, prefix + option + value);
}

private void addGeneralArguments(Commandline cmd) {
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

private void addClasspathArguments(Commandline cmd, Path classpath,
                                   Path sourcepath, boolean java11) {
    addArgument(cmd, "-classpath");

    if (java11) {
        cmd.createArgument().setPath(
            createJava11Classpath(classpath, sourcepath));
        return;
    }

    cmd.createArgument().setPath(classpath);
    addModernPathArguments(cmd, sourcepath);
}

private Path createJava11Classpath(Path classpath, Path sourcepath) {
    Path combinedClasspath = new Path(project);
    Path bootClasspath = getBootClassPath();

    if (bootClasspath.size() > 0) {
        combinedClasspath.append(bootClasspath);
    }
    if (extdirs != null) {
        combinedClasspath.addExtdirs(extdirs);
    }

    combinedClasspath.append(classpath);
    combinedClasspath.append(sourcepath);
    return combinedClasspath;
}

private void addModernPathArguments(Commandline cmd, Path sourcepath) {
    if (sourcepath.size() > 0) {
        addPathArgument(cmd, "-sourcepath", sourcepath);
    }

    if (target != null) {
        addValueArgument(cmd, "-target", target);
    }

    Path bootClasspath = getBootClassPath();
    if (bootClasspath.size() > 0) {
        addPathArgument(cmd, "-bootclasspath", bootClasspath);
    }

    if (extdirs != null && extdirs.size() > 0) {
        addPathArgument(cmd, "-extdirs", extdirs);
    }
}

private void addEncodingArgument(Commandline cmd) {
    if (encoding != null) {
        addValueArgument(cmd, "-encoding", encoding);
    }
}

private void addDebugArgument(Commandline cmd, boolean useDebugLevel,
                              boolean java11) {
    if (!debug) {
        String noDebugArgument = getNoDebugArgument();
        if (noDebugArgument != null) {
            addArgument(cmd, noDebugArgument);
        }
        return;
    }

    if (!useDebugLevel || java11) {
        addArgument(cmd, "-g");
        return;
    }

    String debugLevel = attributes.getDebugLevel();
    addArgument(cmd, debugLevel == null ? "-g" : "-g:" + debugLevel);
}

private void addOptimizationArgument(Commandline cmd) {
    if (optimize) {
        addArgument(cmd, "-O");
    }
}

private void addDependencyArgument(Commandline cmd, boolean java11) {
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

private void addValueArgument(Commandline cmd, String option, String value) {
    addArgument(cmd, option);
    addArgument(cmd, value);
}

private void addPathArgument(Commandline cmd, String option, Path path) {
    addArgument(cmd, option);
    cmd.createArgument().setPath(path);
}

private void addArgument(Commandline cmd, String value) {
    cmd.createArgument().setValue(value);
}