private void determineDependencies() throws IOException {
    initializeDependencyMaps();
    boolean cacheDirty = false;
    Hashtable<String, Vector<String>> dependencyMap = initializeDependencyMap();
    Enumeration<ClassFileInfo> classfileEnum = getClassFiles(destPath).elements();

    while (classfileEnum.hasMoreElements()) {
        ClassFileInfo info = classfileEnum.nextElement();
        log("Adding class info for " + info.className, Project.MSG_DEBUG);
        classFileInfoMap.put(info.className, info);
        Vector<String> dependencyList = getDependencyList(dependencyMap, info);
        if (dependencyList == null) {
            dependencyList = analyzeDependencies(info);
            cacheDirty = true;
            dependencyMap.put(info.className, dependencyList);
        }
        updateAffectedClasses(dependencyList, info);
    }
    determineClasspathDependencies(dependencyMap);
    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}

private void initializeDependencyMaps() {
    affectedClassMap = new Hashtable<>();
    classFileInfoMap = new Hashtable<>();
}

private Hashtable<String, Vector<String>> initializeDependencyMap() throws IOException {
    Hashtable<String, Vector<String>> dependencyMap = new Hashtable<>();
    if (cache != null) {
        File cacheFile = new File(cache, CACHE_FILE_NAME);
        if (cacheFile.exists()) {
            dependencyMap = readCachedDependencies(cacheFile);
        }
    }
    return dependencyMap;
}

private Vector<String> getDependencyList(Hashtable<String, Vector<String>> dependencyMap, ClassFileInfo info) {
    Vector<String> dependencyList = null;
    if (cache != null) {
        File cacheFile = new File(cache, CACHE_FILE_NAME);
        if (cacheFile.exists() && cacheFile.lastModified() > info.absoluteFile.lastModified()) {
            dependencyList = dependencyMap.get(info.className);
        }
    }
    return dependencyList;
}

private Vector<String> analyzeDependencies(ClassFileInfo info) {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);
    Vector<String> dependencyList = new Vector<>();
    Enumeration<String> depEnum = analyzer.getClassDependencies();
    while (depEnum.hasMoreElements()) {
        String dependency = depEnum.nextElement();
        dependencyList.addElement(dependency);
        log("Class " + info.className + " depends on " + dependency, Project.MSG_DEBUG);
    }
    return dependencyList;
}

private void updateAffectedClasses(Vector<String> dependencyList, ClassFileInfo info) {
    Enumeration<String> depEnum = dependencyList.elements();
    while (depEnum.hasMoreElements()) {
        String dependentClass = depEnum.nextElement();
        Hashtable<String, ClassFileInfo> affectedClasses = (Hashtable<String, ClassFileInfo>) affectedClassMap.get(dependentClass);
        if (affectedClasses == null) {
            affectedClasses = new Hashtable<>();
            affectedClassMap.put(dependentClass, affectedClasses);
        }
        affectedClasses.put(info.className, info);
        log(dependentClass + " affects " + info.className, Project.MSG_DEBUG);
    }
}

private void determineClasspathDependencies(Hashtable<String, Vector<String>> dependencyMap) throws IOException {
    classpathDependencies = null;
    Path checkPath = getCheckClassPath();
    if (checkPath != null) {
        classpathDependencies = new Hashtable<>();
        try (AntClassLoader loader = getProject().createClassClassLoader(checkPath)) {
            Hashtable<String, Object> classpathFileCache = new Hashtable<>();
            Object nullFileMarker = new Object();
            for (String className : dependencyMap.keySet()) {
                log("Determining classpath dependencies for " + className, Project.MSG_DEBUG);
                Vector<String> dependencyList = dependencyMap.get(className);
                Hashtable<File, File> dependencies = new Hashtable<>();
                classpathDependencies.put(className, dependencies);
                for (String dependency : dependencyList) {
                    determineClasspathDependency(classpathFileCache, nullFileMarker, className, dependency, dependencies);
                }
            }
        }
    } else {
        log("No classpath to check", Project.MSG_DEBUG);
    }
}

private void determineClasspathDependency(Hashtable<String, Object> classpathFileCache, Object nullFileMarker, String className, String dependency, Hashtable<File, File> dependencies) throws IOException {
    log("Looking for " + dependency, Project.MSG_DEBUG);
    Object classpathFileObject = classpathFileCache.get(dependency);
    if (classpathFileObject == null) {
        classpathFileObject = getClasspathFileObject(nullFileMarker, dependency);
        classpathFileCache.put(dependency, classpathFileObject);
    }
    if (classpathFileObject != nullFileMarker) {
        File jarFile = (File) classpathFileObject;
        log("Adding a classpath dependency on " + jarFile, Project.MSG_DEBUG);
        dependencies.put(jarFile, jarFile);
    }
}

private Object getClasspathFileObject(Object nullFileMarker, String dependency) throws IOException {
    Object classpathFileObject = nullFileMarker;
    if (!dependency.startsWith("java.") && !dependency.startsWith("javax.")) {
        URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
        log("URL is " + classURL, Project.MSG_DEBUG);
        if (classURL != null) {
            classpathFileObject = getClasspathFile(classURL);
            log("Class " + className + " depends on " + classpathFileObject + " due to " + dependency, Project.MSG_DEBUG);
        }
    } else {
        log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
    }
    return classpathFileObject;
}

private Object getClasspathFile(URL classURL) throws IOException {
    Object classpathFileObject = null;
    if (classURL.getProtocol().equals("jar")) {
        String jarFilePath = classURL.getFile();
        int classMarker = jarFilePath.indexOf('!');
        jarFilePath = jarFilePath.substring(0, classMarker);
        if (jarFilePath.startsWith("file:")) {
            classpathFileObject = new File(FileUtils.getFileUtils().fromURI(jarFilePath));
        } else {
            throw new IOException("Bizarre nested path in jar: protocol: " + jarFilePath);
        }
    } else if (classURL.getProtocol().equals("file")) {
        classpathFileObject = new File(FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
    }
    return classpathFileObject;
}