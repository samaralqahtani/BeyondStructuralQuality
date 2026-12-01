private void determineDependencies() throws IOException {
    initializeMaps();
    Hashtable<String, Vector<String>> dependencyMap = initializeDependencyMap();
    Enumeration<ClassFileInfo> classfileEnum = getClassFiles(destPath).elements();

    while (classfileEnum.hasMoreElements()) {
        ClassFileInfo info = getClassFileInfo(classfileEnum);
        Vector<String> dependencyList = getDependencyList(dependencyMap, info);
        updateAffectedClasses(dependencyList, info);
    }

    determineClasspathDependencies(dependencyMap);
    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}

private void initializeMaps() {
    affectedClassMap = new Hashtable<>();
    classFileInfoMap = new Hashtable<>();
    cacheDirty = false;
}

private Hashtable<String, Vector<String>> initializeDependencyMap() throws IOException {
    Hashtable<String, Vector<String>> dependencyMap = new Hashtable<>();
    File cacheFile = null;
    boolean cacheFileExists = true;
    long cacheLastModified = Long.MAX_VALUE;

    if (cache != null) {
        cacheFile = new File(cache, CACHE_FILE_NAME);
        cacheFileExists = cacheFile.exists();
        cacheLastModified = cacheFile.lastModified();
        if (cacheFileExists) {
            dependencyMap = readCachedDependencies(cacheFile);
        }
    }
    return dependencyMap;
}

private ClassFileInfo getClassFileInfo(Enumeration<ClassFileInfo> classfileEnum) {
    ClassFileInfo info = classfileEnum.nextElement();
    log("Adding class info for " + info.className, Project.MSG_DEBUG);
    classFileInfoMap.put(info.className, info);
    return info;
}

private Vector<String> getDependencyList(Hashtable<String, Vector<String>> dependencyMap, ClassFileInfo info) {
    Vector<String> dependencyList = null;

    if (cache != null) {
        if (cacheFileExists && cacheLastModified > info.absoluteFile.lastModified()) {
            dependencyList = dependencyMap.get(info.className);
        }
    }

    if (dependencyList == null) {
        dependencyList = getDependenciesFromAnalyzer(info);
        cacheDirty = true;
        dependencyMap.put(info.className, dependencyList);
    }
    return dependencyList;
}

private Vector<String> getDependenciesFromAnalyzer(ClassFileInfo info) {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);
    Vector<String> dependencyList = new Vector<>();
    Enumeration<String> depEnum = analyzer.getClassDependencies();

    while (depEnum.hasMoreElements()) {
        String o = depEnum.nextElement();
        dependencyList.addElement(o);
        log("Class " + info.className + " depends on " + o, Project.MSG_DEBUG);
    }
    return dependencyList;
}

private void updateAffectedClasses(Vector<String> dependencyList, ClassFileInfo info) {
    Enumeration<String> depEnum = dependencyList.elements();

    while (depEnum.hasMoreElements()) {
        String dependentClass = depEnum.nextElement();
        Hashtable<String, ClassFileInfo> affectedClasses = affectedClassMap.get(dependentClass);

        if (affectedClasses == null) {
            affectedClasses = new Hashtable<>();
            affectedClassMap.put(dependentClass, affectedClasses);
        }

        affectedClasses.put(info.className, info);
        log(dependentClass + " affects " + info.className, Project.MSG_DEBUG);
    }
}

private void determineClasspathDependencies(Hashtable<String, Vector<String>> dependencyMap) {
    classpathDependencies = null;
    Path checkPath = getCheckClassPath();

    if (checkPath != null) {
        classpathDependencies = new Hashtable<>();
        AntClassLoader loader = null;

        try {
            loader = getProject().createClassLoader(checkPath);
            determineJarDependencies(dependencyMap, loader);
        } finally {
            if (loader != null) {
                loader.cleanup();
            }
        }
    } else {
        log("No classpath to check", Project.MSG_DEBUG);
    }
}

private void determineJarDependencies(Hashtable<String, Vector<String>> dependencyMap, AntClassLoader loader) throws IOException {
    Hashtable<String, Object> classpathFileCache = new Hashtable<>();
    Object nullFileMarker = new Object();

    for (Enumeration<String> e = dependencyMap.keys(); e.hasMoreElements();) {
        String className = e.nextElement();
        log("Determining classpath dependencies for " + className, Project.MSG_DEBUG);
        Vector<String> dependencyList = dependencyMap.get(className);
        Hashtable<File, File> dependencies = new Hashtable<>();
        classpathDependencies.put(className, dependencies);
        determineJarDependencyForClass(dependencyList, className, loader, classpathFileCache, nullFileMarker, dependencies);
    }
}

private void determineJarDependencyForClass(Vector<String> dependencyList, String className, AntClassLoader loader, Hashtable<String, Object> classpathFileCache, Object nullFileMarker, Hashtable<File, File> dependencies) throws IOException {
    Enumeration<String> e2 = dependencyList.elements();

    while (e2.hasMoreElements()) {
        String dependency = e2.nextElement();
        log("Looking for " + dependency, Project.MSG_DEBUG);
        Object classpathFileObject = classpathFileCache.get(dependency);
        if (classpathFileObject == null) {
            classpathFileObject = determineClasspathFileObject(dependency, loader, nullFileMarker);
            classpathFileCache.put(dependency, classpathFileObject);
        }
        if (classpathFileObject != nullFileMarker) {
            File jarFile = (File) classpathFileObject;
            log("Adding a classpath dependency on " + jarFile, Project.MSG_DEBUG);
            dependencies.put(jarFile, jarFile);
        }
    }
}

private Object determineClasspathFileObject(String dependency, AntClassLoader loader, Object nullFileMarker) throws IOException {
    Object classpathFileObject = nullFileMarker;

    if (!dependency.startsWith("java.") && !dependency.startsWith("javax.")) {
        URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
        log("URL is " + classURL, Project.MSG_DEBUG);
        if (classURL != null) {
            classpathFileObject = getClasspathFileObject(classURL, classpathFileObject);
        }
    } else {
        log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
    }
    return classpathFileObject;
}

private Object getClasspathFileObject(URL classURL, Object classpathFileObject) throws IOException {
    if (classURL.getProtocol().equals("jar")) {
        classpathFileObject = getJarFileObject(classURL);
    } else if (classURL.getProtocol().equals("file")) {
        classpathFileObject = new File(FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
    }
    return classpathFileObject;
}

private File getJarFileObject(URL classURL) throws IOException {
    String jarFilePath = classURL.getFile();
    int classMarker = jarFilePath.indexOf('!');
    jarFilePath = jarFilePath.substring(0, classMarker);
    if (jarFilePath.startsWith("file:")) {
        return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
    } else {
        throw new IOException("Bizarre nested path in jar: protocol: " + jarFilePath);
    }
}