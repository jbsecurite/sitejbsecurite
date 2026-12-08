package fr.jbsecurite.frontoffice;

import static org.assertj.core.api.Assertions.assertThat;

import fr.jbsecurite.frontoffice.model.MediaCrop;
import org.junit.jupiter.api.Test;

class MediaCropTest {

    @Test
    void zoomOutIsAllowedDownToTheMinimum() {
        assertThat(MediaCrop.clampZoom(0.7)).isEqualTo(0.7);
        assertThat(MediaCrop.clampZoom(0.1)).isEqualTo(MediaCrop.MIN_ZOOM);
        assertThat(MediaCrop.style(50, 50, 0.7)).contains("--crop-zoom:0.70");
    }

    @Test
    void defaultFramingStaysAtNeutralZoom() {
        assertThat(MediaCrop.DEFAULT_STYLE).contains("--crop-zoom:1.00");
    }
}
