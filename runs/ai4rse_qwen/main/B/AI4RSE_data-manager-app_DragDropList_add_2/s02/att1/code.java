public void add(int index, T item) {
    Objects.requireNonNull(item);
    validateIndex(index);
    
    if (shouldSkipAddition(index, item)) {
        return;
    }

    DragDropItem<T> constructedItem = new DragDropItem<>(item);
    addItemAtIndex(index, constructedItem);
    updateDraggable();
    
    setupDropListeners(constructedItem);
    setupDragListeners(constructedItem);
}

private void validateIndex(int index) {
    if (index < 0 || index > items.size()) {
        throw new IndexOutOfBoundsException("Index out of bounds");
    }
}

private boolean shouldSkipAddition(int index, T item) {
    return !(index == 0 || index == items.size()) && getAt(index) == item;
}

private void addItemAtIndex(int index, DragDropItem<T> constructedItem) {
    if (index == 0) {
        handleAddFirst(constructedItem);
    } else if (index == items.size()) {
        handleAddLast(constructedItem);
    } else {
        handleAddMiddle(index, constructedItem);
    }
}

private void handleAddFirst(DragDropItem<T> constructedItem) {
    items.addFirst(constructedItem);
    getContent().addComponentAsFirst(constructedItem);
}

private void handleAddLast(DragDropItem<T> constructedItem) {
    items.add(constructedItem);
    getContent().add(constructedItem);
    constructedItem.setDropAfterEnabled(true);
}

private void handleAddMiddle(int index, DragDropItem<T> constructedItem) {
    DragDropItem<T> currentItemAtTheIndex = items.get(index);
    int componentIndex = getContent().indexOf(currentItemAtTheIndex);
    items.add(index, constructedItem);
    getContent().addComponentAtIndex(componentIndex, constructedItem);
}

private void setupDropListeners(DragDropItem<T> constructedItem) {
    constructedItem.addDropBeforeListener(dropEvent -> handleDropEvent(dropEvent, constructedItem, false));
    constructedItem.addDropAfterListener(dropEvent -> handleDropEvent(dropEvent, constructedItem, true));
}

private void handleDropEvent(DropEvent dropEvent, DragDropItem<T> constructedItem, boolean isDropAfter) {
    if (dropEvent.getDragSourceComponent().isEmpty()) {
        return;
    }
    
    if (isValidDropEvent(dropEvent)) {
        DragDropItem<?> sourceDragDropItem = (DragDropItem<?>) dropEvent.getDragSourceComponent().orElseThrow();
        DragDropItem<?> targetDragDropItem = (DragDropItem<?>) dropEvent.getComponent();
        
        var dropPosition = items.indexOf(targetDragDropItem);
        int finalPosition = isDropAfter ? dropPosition + 1 : dropPosition;
        
        //unchecked cast is fine as itemClazz is of Class<T> and the item class is always the generic class of the DragDropItem
        move(finalPosition, (DragDropItem<T>) sourceDragDropItem);
    }
}

private boolean isValidDropEvent(DropEvent dropEvent) {
    return dropEvent.getDragSourceComponent().orElseThrow() instanceof DragDropItem<?> sourceDragDropItem
            && dropEvent.getComponent() instanceof DragDropItem<?> targetDragDropItem
            && itemClazz.equals(targetDragDropItem.getItem().getClass())
            && itemClazz.equals(sourceDragDropItem.getItem().getClass());
}

private void setupDragListeners(DragDropItem<T> constructedItem) {
    constructedItem.addDragStartListener(this::handleDragStart);
    constructedItem.addDragEndListener(this::handleDragEnd);
}

private void handleDragStart(DragStartEvent<DragDropItem<T>> dragStartEvent) {
    items.forEach(it -> it.setDropActive(true));
    
    int draggedIdx = items.indexOf(dragStartEvent.getComponent());
    updateAdjacentItemsForDrag(draggedIdx);
    
    dragStartEvent.getComponent().setDropActive(false);
    //we cannot use Component#setVisible as we need the client dropend event to be propagated.
    //with setVisible(false) client events are no longer forwarded https://vaadin.com/docs/latest/flow/create-ui/basic-features#visibility.
    dragStartEvent.getComponent().setClassName(INVISIBLE_CSS, true);
}

private void updateAdjacentItemsForDrag(int draggedIdx) {
    if (draggedIdx > 0) {
        DragDropItem<T> previous = items.get(draggedIdx - 1);
        previous.setDropAfterEnabled(false);
    }
    if (draggedIdx < items.size() - 1) {
        DragDropItem<T> nextItem = items.get(draggedIdx + 1);
        nextItem.setDropBeforeEnabled(false);
    }
}

private void handleDragEnd(DragEndEvent<DragDropItem<T>> dragEndEvent) {
    items.forEach(it -> it.setDropActive(false));
    dragEndEvent.getComponent().setClassName(INVISIBLE_CSS, false);
    //clear changes made during dragstarted
    updateDropTargets();
}