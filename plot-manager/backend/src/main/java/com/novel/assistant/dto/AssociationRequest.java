package com.novel.assistant.dto;

/**
 * Body for adding a segment association:
 * world-view endpoint uses { worldViewId }, character endpoint uses { characterId }.
 */
public class AssociationRequest {
    private Long worldViewId;
    private Long characterId;

    public Long getWorldViewId() {
        return worldViewId;
    }

    public void setWorldViewId(Long worldViewId) {
        this.worldViewId = worldViewId;
    }

    public Long getCharacterId() {
        return characterId;
    }

    public void setCharacterId(Long characterId) {
        this.characterId = characterId;
    }
}
