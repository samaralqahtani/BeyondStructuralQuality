public void add(int index, T item) {
    validateInput(index, item);

    DragDropItem<T> constructedItem = createDragDropItem(item);
    addItemToList(index, constructedItem);
    configureDragDropBehavior(constructedItem);

    updateDraggable();
}

private void validateInput(int index, T item) {
    Objects.requireNonNull(item, "Item cannot be null");
    if (index < 0 || index > items.size()) {
        throw new IndexOutOfBoundsException("Index out of bounds");
    }
    if (index != 0 && index != items.size() && getAt(index) == item) {
        throw new IllegalArgumentException("Duplicate item at the same index");
    }
}

private DragDropItem<T> createDragDropItem(T item) {
    return new DragDropItem<>(item);
}

private void addItemToList(int index, DragDropItem<T> constructedItem) {
    if (index == 0) {
        addItemAsFirst(constructedItem);
    } else if (index == items.size()) {
        addItemAsLast(constructedItem);
    } else {
        addItemAtIndex(index, constructedItem);
    }
}

private void addItemAsFirst(DragDropItem<T> constructedItem) {
    items.addFirst(constructedItem);
    getContent().addComponentAsFirst(constructedItem);
}

private void addItemAsLast(DragDropItem<T> constructedItem) {
    items.add(constructedItem);
    getContent().add(constructedItem);
    constructedItem.setDropAfterEnabled(true);
}

private void addItemAtIndex(int index, DragDropItem<T> constructedItem) {
    DragDropItem<T> currentItemAtTheIndex = items.get(index);
    int componentIndex = getContent().indexOf(currentItemAtTheIndex);
    items.add(index, constructedItem);
    getContent().addComponentAtIndex(componentIndex, constructedItem);
}

private void configureDragDropBehavior(DragDropItem<T> constructedItem) {
    addDropListeners(constructedItem);
    addDragListeners(constructedItem);
}

private void addDropListeners(DragDropItem<T> constructedItem) {
    constructedItem.addDropBeforeListener(dropEvent -> handleDropEvent(dropEvent, false));
    constructedItem.addDropAfterListener(dropEvent -> handleDropEvent(dropEvent, true));
}

private void handleDropEvent(DragDropEvent dropEvent, boolean isAfter) {
    dropEvent.getDragSourceComponent().ifPresent(source -> {
        if (isValidDropEvent(source, dropEvent.getComponent())) {
            int dropPosition = items.indexOf((DragDropItem<T>) dropEvent.getComponent());
            move(isAfter ? dropPosition + 1 : dropPosition, (DragDropItem<T>) source);
        }
    });
}

private boolean isValidDropEvent(Object source, Object target) {
    return source instanceof DragDropItem<?> sourceDragDropItem
            && target instanceof DragDropItem<?> targetDragDropItem
            && itemClazz.equals(targetDragDropItem.getItem().getClass())
            && itemClazz.equals(sourceDragDropItem.getItem().getClass());
}

private void addDragListeners(DragDropItem<T> constructedItem) {
    constructedItem.addDragStartListener(this::handleDragStartEvent);
    constructedItem.addDragEndListener(this::handleDragEndEvent);
}

private void handleDragStartEvent(DragStartEvent dragStartEvent) {
    items.forEach(it -> it.setDropActive(true));
    int draggedIdx = items.indexOf(dragStartEvent.getComponent());
    disableDropTargetsAroundDraggedItem(draggedIdx);
    setDraggedItemInvisible(dragStartEvent.getComponent());
}

private void disableDropTargetsAroundDraggedItem(int draggedIdx) {
    if (draggedIdx > 0) {
        items.get(draggedIdx - 1).setDropAfterEnabled(false);
    }
    if (draggedIdx < items.size() - 1) {
        items.get(draggedIdx + 1).setDropBeforeEnabled(false);
    }
}

private void setDraggedItemInvisible(DragDropItem<T> draggedItem) {
    draggedItem.setDropActive(false);
    draggedItem.setClassName(INVISIBLE_CSS, true);
}

private void handleDragEndEvent(DragEndEvent dragEndEvent) {
    items.forEach(it -> it.setDropActive(false));
    dragEndEvent.getComponent().setClassName(INVISIBLE_CSS, false);
    updateDropTargets();
}