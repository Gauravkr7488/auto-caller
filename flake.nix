
{
  description = "Minimal Android Kotlin Dev (Real Device Only)";

  inputs.nixpkgs.url = "github:NixOS/nixpkgs/nixos-unstable";

  outputs = { self, nixpkgs }:
    let
      system = "x86_64-linux";
      pkgs = import nixpkgs {
        inherit system;
        config = {
          allowUnfree = true;
          android_sdk.accept_license = true;
        };
      };

      androidSdk = pkgs.androidenv.composeAndroidPackages {
        platformVersions = [ "36" ];
        buildToolsVersions = [ "36.0.0" ];
        includeEmulator = false;
        includeSystemImages = false;
      };

    in {
      devShells.${system}.default = pkgs.mkShell {
        buildInputs = [
          pkgs.android-studio
          pkgs.jdk17
          pkgs.gradle
          androidSdk.androidsdk
        ];

        ANDROID_HOME = "${androidSdk.androidsdk}/libexec/android-sdk";
        ANDROID_SDK_ROOT = "${androidSdk.androidsdk}/libexec/android-sdk";

        shellHook = ''
          export PATH=$ANDROID_HOME/platform-tools:$PATH
          echo "📱 Minimal Android Kotlin dev ready (real device mode)"
          zsh
        '';
      };
    };
}
