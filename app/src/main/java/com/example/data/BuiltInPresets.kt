package com.example.data

import com.example.model.SocialPreset

object BuiltInPresets {
  val all: List<SocialPreset> =
    listOf(
      // Instagram
      SocialPreset("ig_post", "Instagram", "Post (Square)", 1080, 1080),
      SocialPreset("ig_portrait", "Instagram", "Portrait", 1080, 1350),
      SocialPreset("ig_story", "Instagram", "Story / Reel", 1080, 1920),
      SocialPreset("ig_profile", "Instagram", "Profile Picture", 320, 320),
      // Facebook
      SocialPreset("fb_post", "Facebook", "Shared Post", 1200, 630),
      SocialPreset("fb_cover", "Facebook", "Page Cover", 851, 315),
      SocialPreset("fb_profile", "Facebook", "Profile Picture", 320, 320),
      // TikTok
      SocialPreset("tt_cover", "TikTok", "Video Cover", 1080, 1920),
      SocialPreset("tt_profile", "TikTok", "Profile Picture", 200, 200),
      // YouTube
      SocialPreset("yt_thumb", "YouTube", "Video Thumbnail", 1280, 720),
      SocialPreset("yt_banner", "YouTube", "Channel Banner", 2560, 1440),
      // WhatsApp
      SocialPreset("wa_profile", "WhatsApp", "Profile Photo", 500, 500),
      // LinkedIn
      SocialPreset("li_profile", "LinkedIn", "Profile Photo", 400, 400),
      SocialPreset("li_banner", "LinkedIn", "Profile Banner", 1584, 396),
    )

  val platforms: List<String> =
    listOf("All", "Custom", "Instagram", "Facebook", "TikTok", "YouTube", "WhatsApp", "LinkedIn")
}
