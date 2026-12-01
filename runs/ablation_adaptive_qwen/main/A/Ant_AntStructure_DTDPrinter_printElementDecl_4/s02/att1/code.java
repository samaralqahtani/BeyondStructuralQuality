public void printElementDecl(PrintWriter out, Project p,
                             String name, Class element) {

    if (visited.containsKey(name)) {
        return;
    }
    visited.put(name, "");

    IntrospectionHelper ih = getIntrospectionHelper(p, element);
    if (ih == null) {
        return;
    }

    if (isReferenceClass(element)) {
        printReferenceElement(out, name);
        return;
    }

    List<String> nestedElements = getNestedElementsList(ih, element);
    printElementDefinition(out, name, nestedElements);
    printAttributeList(out, name, ih);
    
    // Process nested elements recursively
    for (String nestedName : nestedElements) {
        if (shouldProcessNestedElement(nestedName)) {
            printElementDecl(out, p, nestedName, ih.getElementType(nestedName));
        }
    }
}

private IntrospectionHelper getIntrospectionHelper(Project p, Class element) {
    try {
        return IntrospectionHelper.getHelper(p, element);
    } catch (Throwable t) {
        return null;
    }
}

private boolean isReferenceClass(Class element) {
    return org.apache.tools.ant.types.Reference.class.equals(element);
}

private void printReferenceElement(PrintWriter out, String name) {
    StringBuilder sb = new StringBuilder("<!ELEMENT ");
    sb.append(name).append(" EMPTY>").append(LINE_SEP);
    sb.append("<!ATTLIST ").append(name);
    sb.append(LINE_SEP).append("          id ID #IMPLIED");
    sb.append(LINE_SEP).append("          refid IDREF #IMPLIED");
    sb.append(">").append(LINE_SEP);
    out.println(sb);
}

private List<String> getNestedElementsList(IntrospectionHelper ih, Class element) {
    List<String> elements = new ArrayList<>();
    
    if (ih.supportsCharacters()) {
        elements.add("#PCDATA");
    }

    if (TaskContainer.class.isAssignableFrom(element)) {
        elements.add(TASKS);
    }

    Enumeration e = ih.getNestedElements();
    while (e.hasMoreElements()) {
        elements.add((String) e.nextElement());
    }
    
    return elements;
}

private void printElementDefinition(PrintWriter out, String name, List<String> elements) {
    StringBuilder sb = new StringBuilder("<!ELEMENT ");
    sb.append(name).append(" ");

    if (elements.isEmpty()) {
        sb.append("EMPTY");
    } else {
        sb.append("(");
        for (int i = 0; i < elements.size(); i++) {
            if (i != 0) {
                sb.append(" | ");
            }
            sb.append(elements.get(i));
        }
        sb.append(")");
        if (elements.size() > 1 || !elements.get(0).equals("#PCDATA")) {
            sb.append("*");
        }
    }
    sb.append(">");
    out.println(sb);
}

private void printAttributeList(PrintWriter out, String name, IntrospectionHelper ih) {
    StringBuilder sb = new StringBuilder("<!ATTLIST ");
    sb.append(name);
    sb.append(LINE_SEP).append("          id ID #IMPLIED");

    Enumeration e = ih.getAttributes();
    while (e.hasMoreElements()) {
        String attrName = (String) e.nextElement();
        if ("id".equals(attrName)) {
            continue;
        }

        sb.append(LINE_SEP).append("          ")
            .append(attrName).append(" ");
            
        Class type = ih.getAttributeType(attrName);
        String attributeType = getAttributeType(type);
        sb.append(attributeType).append(" #IMPLIED");
    }
    sb.append(">").append(LINE_SEP);
    out.println(sb);
}

private String getAttributeType(Class type) {
    if (type.equals(java.lang.Boolean.class) || type.equals(java.lang.Boolean.TYPE)) {
        return BOOLEAN;
    } else if (Reference.class.isAssignableFrom(type)) {
        return "IDREF";
    } else if (EnumeratedAttribute.class.isAssignableFrom(type)) {
        return getEnumeratedAttributeType(type);
    } else if (isEnumClass(type)) {
        return getEnumValueType(type);
    } else {
        return "CDATA";
    }
}

private String getEnumeratedAttributeType(Class type) {
    try {
        EnumeratedAttribute ea = (EnumeratedAttribute) type.newInstance();
        String[] values = ea.getValues();
        if (values == null || values.length == 0 || !areNmtokens(values)) {
            return "CDATA";
        } else {
            return "(" + String.join(" | ", values) + ")";
        }
    } catch (InstantiationException | IllegalAccessException e) {
        return "CDATA";
    }
}

private boolean isEnumClass(Class type) {
    return type.getSuperclass() != null && 
           type.getSuperclass().getName().equals("java.lang.Enum");
}

private String getEnumValueType(Class type) {
    try {
        Object[] values = (Object[]) type.getMethod("values", (Class[]) null)
            .invoke(null, (Object[]) null);
        if (values.length == 0) {
            return "CDATA";
        } else {
            List<String> valueNames = new ArrayList<>();
            for (Object value : values) {
                valueNames.add((String) type.getMethod("name", (Class[]) null)
                    .invoke(value, (Object[]) null));
            }
            return "(" + String.join(" | ", valueNames) + ")";
        }
    } catch (Exception e) {
        return "CDATA";
    }
}

private boolean shouldProcessNestedElement(String nestedName) {
    return !"#PCDATA".equals(nestedName) && 
           !TASKS.equals(nestedName) && 
           !TYPES.equals(nestedName);
}