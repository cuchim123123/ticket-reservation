package ecms.modules.planning.application.model;

public record EventCover(String mediaType, byte[] image) {
  public EventCover {
    image = image.clone();
  }

  @Override
  public byte[] image() {
    return image.clone();
  }
}
