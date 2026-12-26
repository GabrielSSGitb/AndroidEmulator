#Requires -Version 5.1
<#
.SYNOPSIS
    Kotlin Studio wizard: fill in the fields and generate the project.

.DESCRIPTION
    A WPF window, built from XAML at runtime - it opens instantly, with nothing to
    compile first, and draws as vectors so it stays sharp on high DPI screens.

    The actual generation is done by scripts/generate.ps1; this only collects, previews
    and validates the fields.
#>
param(
    [string]$BaseFolder = ""
)

$ErrorActionPreference = 'Stop'

# ---------------------------------------------------------------------- dpi
#
# powershell.exe is not marked DPI aware, so at 125%/150% Windows stretches whatever we
# draw as a bitmap - that is what makes a plain Windows Forms dialog look blurry.
# Declaring awareness before the first window exists lets WPF render at native pixels.
Add-Type -Namespace KotlinStudio -Name Dpi -MemberDefinition @'
[DllImport("user32.dll")] public static extern bool SetProcessDPIAware();
[DllImport("shcore.dll")] public static extern int SetProcessDpiAwareness(int value);
'@ -ErrorAction SilentlyContinue

try { [void][KotlinStudio.Dpi]::SetProcessDpiAwareness(2) } catch { }
try { [void][KotlinStudio.Dpi]::SetProcessDPIAware() } catch { }

Add-Type -AssemblyName PresentationFramework, PresentationCore, WindowsBase, System.Xaml
Add-Type -AssemblyName System.Windows.Forms

$Root = Split-Path -Parent $PSScriptRoot
$Generator = Join-Path $PSScriptRoot 'generate.ps1'
if ([string]::IsNullOrWhiteSpace($BaseFolder)) { $BaseFolder = Split-Path -Parent $Root }

$Devices = [ordered]@{
    'pixel9'    = 'Pixel 9  -  412 x 923'
    'pixel9pro' = 'Pixel 9 Pro XL  -  448 x 998'
    'pixel7a'   = 'Pixel 7a  -  412 x 892'
    'galaxys24' = 'Galaxy S24  -  384 x 832'
    'compact'   = 'Compact 5in  -  360 x 640'
    'foldopen'  = 'Foldable, open  -  674 x 841'
    'tablet10'  = 'Tablet 10in  -  800 x 1180'
}

function ToSlug([string]$text) {
    $decomposed = $text.Normalize([Text.NormalizationForm]::FormD)
    $clean = New-Object Text.StringBuilder
    foreach ($c in $decomposed.ToCharArray()) {
        if ([Globalization.CharUnicodeInfo]::GetUnicodeCategory($c) -ne [Globalization.UnicodeCategory]::NonSpacingMark) {
            [void]$clean.Append($c)
        }
    }
    $slug = ($clean.ToString() -replace '[^a-zA-Z0-9]+', '-').Trim('-').ToLower()
    if ([string]::IsNullOrWhiteSpace($slug)) { return 'kotlin-app' }
    return $slug
}

# --------------------------------------------------------------------- xaml

$Xaml = @'
<Window xmlns="http://schemas.microsoft.com/winfx/2006/xaml/presentation"
        xmlns:x="http://schemas.microsoft.com/winfx/2006/xaml"
        Title="Kotlin Studio" Width="1012" Height="676"
        WindowStartupLocation="CenterScreen" WindowStyle="None"
        AllowsTransparency="True" Background="Transparent" ResizeMode="NoResize"
        FontFamily="Segoe UI" UseLayoutRounding="True" SnapsToDevicePixels="True"
        TextOptions.TextRenderingMode="ClearType" TextOptions.TextFormattingMode="Ideal">

  <Window.Resources>
    <SolidColorBrush x:Key="Bg" Color="#0D0F15"/>
    <SolidColorBrush x:Key="Field" Color="#141821"/>
    <SolidColorBrush x:Key="Line" Color="#232A38"/>
    <SolidColorBrush x:Key="Ink" Color="#E8EBF4"/>
    <SolidColorBrush x:Key="Muted" Color="#8D97AE"/>
    <SolidColorBrush x:Key="Faint" Color="#5C667E"/>
    <SolidColorBrush x:Key="Accent" Color="#5B7CFF"/>
    <SolidColorBrush x:Key="Good" Color="#3DD68C"/>
    <SolidColorBrush x:Key="Bad" Color="#FF6B6B"/>

    <Style x:Key="FieldLabel" TargetType="TextBlock">
      <Setter Property="Foreground" Value="{StaticResource Muted}"/>
      <Setter Property="FontSize" Value="10.5"/>
      <Setter Property="FontWeight" Value="SemiBold"/>
      <Setter Property="Margin" Value="2,0,0,5"/>
    </Style>

    <Style TargetType="TextBox">
      <Setter Property="Foreground" Value="{StaticResource Ink}"/>
      <Setter Property="FontSize" Value="13"/>
      <Setter Property="CaretBrush" Value="#5B7CFF"/>
      <Setter Property="SelectionBrush" Value="#5B7CFF"/>
      <Setter Property="Padding" Value="11,0"/>
      <Setter Property="Height" Value="38"/>
      <Setter Property="VerticalContentAlignment" Value="Center"/>
      <Setter Property="Template">
        <Setter.Value>
          <ControlTemplate TargetType="TextBox">
            <Border x:Name="Shell" CornerRadius="8" Background="{StaticResource Field}"
                    BorderBrush="{StaticResource Line}" BorderThickness="1" SnapsToDevicePixels="True">
              <ScrollViewer x:Name="PART_ContentHost" Padding="{TemplateBinding Padding}"
                            VerticalContentAlignment="{TemplateBinding VerticalContentAlignment}"
                            Background="Transparent" BorderThickness="0" Focusable="False"
                            HorizontalScrollBarVisibility="Hidden" VerticalScrollBarVisibility="Hidden"/>
            </Border>
            <ControlTemplate.Triggers>
              <Trigger Property="IsMouseOver" Value="True">
                <Setter TargetName="Shell" Property="BorderBrush" Value="#39425A"/>
              </Trigger>
              <Trigger Property="IsKeyboardFocused" Value="True">
                <Setter TargetName="Shell" Property="BorderBrush" Value="{StaticResource Accent}"/>
                <Setter TargetName="Shell" Property="Background" Value="#171C28"/>
              </Trigger>
            </ControlTemplate.Triggers>
          </ControlTemplate>
        </Setter.Value>
      </Setter>
    </Style>

    <Style x:Key="Primary" TargetType="Button">
      <Setter Property="Foreground" Value="White"/>
      <Setter Property="FontSize" Value="13"/>
      <Setter Property="FontWeight" Value="SemiBold"/>
      <Setter Property="Cursor" Value="Hand"/>
      <Setter Property="Template">
        <Setter.Value>
          <ControlTemplate TargetType="Button">
            <Border x:Name="Shell" CornerRadius="9" Background="{StaticResource Accent}" Padding="20,10">
              <ContentPresenter HorizontalAlignment="Center" VerticalAlignment="Center"/>
            </Border>
            <ControlTemplate.Triggers>
              <Trigger Property="IsMouseOver" Value="True">
                <Setter TargetName="Shell" Property="Background" Value="#6E8BFF"/>
              </Trigger>
              <Trigger Property="IsPressed" Value="True">
                <Setter TargetName="Shell" Property="Background" Value="#4868E6"/>
              </Trigger>
              <Trigger Property="IsEnabled" Value="False">
                <Setter TargetName="Shell" Property="Background" Value="#2A3246"/>
                <Setter Property="Foreground" Value="#737D94"/>
              </Trigger>
            </ControlTemplate.Triggers>
          </ControlTemplate>
        </Setter.Value>
      </Setter>
    </Style>

    <Style x:Key="Ghost" TargetType="Button" BasedOn="{StaticResource Primary}">
      <Setter Property="Foreground" Value="{StaticResource Ink}"/>
      <Setter Property="FontWeight" Value="Normal"/>
      <Setter Property="Template">
        <Setter.Value>
          <ControlTemplate TargetType="Button">
            <Border x:Name="Shell" CornerRadius="9" Background="Transparent"
                    BorderBrush="{StaticResource Line}" BorderThickness="1" Padding="18,10">
              <ContentPresenter HorizontalAlignment="Center" VerticalAlignment="Center"/>
            </Border>
            <ControlTemplate.Triggers>
              <Trigger Property="IsMouseOver" Value="True">
                <Setter TargetName="Shell" Property="Background" Value="#1A2030"/>
                <Setter TargetName="Shell" Property="BorderBrush" Value="#39425A"/>
              </Trigger>
            </ControlTemplate.Triggers>
          </ControlTemplate>
        </Setter.Value>
      </Setter>
    </Style>

    <Style x:Key="WindowButton" TargetType="Button">
      <Setter Property="Foreground" Value="{StaticResource Muted}"/>
      <Setter Property="FontSize" Value="12"/>
      <Setter Property="Cursor" Value="Hand"/>
      <Setter Property="Width" Value="34"/>
      <Setter Property="Height" Value="28"/>
      <Setter Property="Template">
        <Setter.Value>
          <ControlTemplate TargetType="Button">
            <Border x:Name="Shell" CornerRadius="7" Background="Transparent">
              <ContentPresenter HorizontalAlignment="Center" VerticalAlignment="Center"/>
            </Border>
            <ControlTemplate.Triggers>
              <Trigger Property="IsMouseOver" Value="True">
                <Setter TargetName="Shell" Property="Background" Value="#1E2432"/>
                <Setter Property="Foreground" Value="{StaticResource Ink}"/>
              </Trigger>
            </ControlTemplate.Triggers>
          </ControlTemplate>
        </Setter.Value>
      </Setter>
    </Style>

    <!-- Segmented control: three radio buttons that look like one pill group. -->
    <Style x:Key="Segment" TargetType="RadioButton">
      <Setter Property="Foreground" Value="{StaticResource Muted}"/>
      <Setter Property="FontSize" Value="12"/>
      <Setter Property="Cursor" Value="Hand"/>
      <Setter Property="Template">
        <Setter.Value>
          <ControlTemplate TargetType="RadioButton">
            <Border x:Name="Shell" CornerRadius="7" Background="Transparent" Padding="16,7" Margin="0,0,4,0">
              <ContentPresenter HorizontalAlignment="Center" VerticalAlignment="Center"/>
            </Border>
            <ControlTemplate.Triggers>
              <Trigger Property="IsMouseOver" Value="True">
                <Setter TargetName="Shell" Property="Background" Value="#1C2230"/>
              </Trigger>
              <Trigger Property="IsChecked" Value="True">
                <Setter TargetName="Shell" Property="Background" Value="#243054"/>
                <Setter Property="Foreground" Value="#C7D2FF"/>
                <Setter Property="FontWeight" Value="SemiBold"/>
              </Trigger>
            </ControlTemplate.Triggers>
          </ControlTemplate>
        </Setter.Value>
      </Setter>
    </Style>

    <Style TargetType="CheckBox">
      <Setter Property="Foreground" Value="{StaticResource Ink}"/>
      <Setter Property="FontSize" Value="12"/>
      <Setter Property="Cursor" Value="Hand"/>
      <Setter Property="Template">
        <Setter.Value>
          <ControlTemplate TargetType="CheckBox">
            <StackPanel Orientation="Horizontal" Background="Transparent">
              <Border x:Name="Box" Width="17" Height="17" CornerRadius="5"
                      Background="{StaticResource Field}" BorderBrush="{StaticResource Line}"
                      BorderThickness="1" VerticalAlignment="Center">
                <Path x:Name="Tick" Data="M 0,3.6 L 3.1,6.6 L 8.4,0.6" Stroke="White" StrokeThickness="1.9"
                      StrokeEndLineCap="Round" StrokeStartLineCap="Round"
                      HorizontalAlignment="Center" VerticalAlignment="Center" Visibility="Collapsed"/>
              </Border>
              <ContentPresenter Margin="9,0,0,0" VerticalAlignment="Center"/>
            </StackPanel>
            <ControlTemplate.Triggers>
              <Trigger Property="IsMouseOver" Value="True">
                <Setter TargetName="Box" Property="BorderBrush" Value="#39425A"/>
              </Trigger>
              <Trigger Property="IsChecked" Value="True">
                <Setter TargetName="Box" Property="Background" Value="{StaticResource Accent}"/>
                <Setter TargetName="Box" Property="BorderBrush" Value="{StaticResource Accent}"/>
                <Setter TargetName="Tick" Property="Visibility" Value="Visible"/>
              </Trigger>
              <Trigger Property="IsEnabled" Value="False">
                <Setter Property="Foreground" Value="{StaticResource Faint}"/>
              </Trigger>
            </ControlTemplate.Triggers>
          </ControlTemplate>
        </Setter.Value>
      </Setter>
    </Style>

    <Style x:Key="DropItem" TargetType="ComboBoxItem">
      <Setter Property="Foreground" Value="{StaticResource Ink}"/>
      <Setter Property="FontSize" Value="12.5"/>
      <Setter Property="Cursor" Value="Hand"/>
      <Setter Property="Template">
        <Setter.Value>
          <ControlTemplate TargetType="ComboBoxItem">
            <Border x:Name="Shell" CornerRadius="6" Background="Transparent" Padding="11,8" Margin="0,1">
              <ContentPresenter/>
            </Border>
            <ControlTemplate.Triggers>
              <Trigger Property="IsMouseOver" Value="True">
                <Setter TargetName="Shell" Property="Background" Value="#1E2535"/>
              </Trigger>
              <Trigger Property="IsSelected" Value="True">
                <Setter TargetName="Shell" Property="Background" Value="#243054"/>
                <Setter Property="Foreground" Value="#C7D2FF"/>
              </Trigger>
            </ControlTemplate.Triggers>
          </ControlTemplate>
        </Setter.Value>
      </Setter>
    </Style>

    <Style TargetType="ComboBox">
      <Setter Property="Foreground" Value="{StaticResource Ink}"/>
      <Setter Property="FontSize" Value="13"/>
      <Setter Property="Height" Value="38"/>
      <Setter Property="Cursor" Value="Hand"/>
      <Setter Property="ItemContainerStyle" Value="{StaticResource DropItem}"/>
      <Setter Property="Template">
        <Setter.Value>
          <ControlTemplate TargetType="ComboBox">
            <Grid>
              <ToggleButton Focusable="False" ClickMode="Press"
                            IsChecked="{Binding IsDropDownOpen, Mode=TwoWay, RelativeSource={RelativeSource TemplatedParent}}">
                <ToggleButton.Template>
                  <ControlTemplate TargetType="ToggleButton">
                    <Border x:Name="Shell" CornerRadius="8" Background="{StaticResource Field}"
                            BorderBrush="{StaticResource Line}" BorderThickness="1">
                      <Grid TextElement.Foreground="#E8EBF4">
                        <ContentPresenter Margin="11,0,32,0" VerticalAlignment="Center"
                                          Content="{Binding SelectionBoxItem, RelativeSource={RelativeSource AncestorType=ComboBox}}"/>
                        <Path Data="M 0,0 L 4.5,4.5 L 9,0" Stroke="#8D97AE" StrokeThickness="1.5"
                              StrokeEndLineCap="Round" StrokeStartLineCap="Round"
                              HorizontalAlignment="Right" VerticalAlignment="Center" Margin="0,2,13,0"/>
                      </Grid>
                    </Border>
                    <ControlTemplate.Triggers>
                      <Trigger Property="IsMouseOver" Value="True">
                        <Setter TargetName="Shell" Property="BorderBrush" Value="#39425A"/>
                      </Trigger>
                      <Trigger Property="IsChecked" Value="True">
                        <Setter TargetName="Shell" Property="BorderBrush" Value="{StaticResource Accent}"/>
                      </Trigger>
                    </ControlTemplate.Triggers>
                  </ControlTemplate>
                </ToggleButton.Template>
              </ToggleButton>
              <Popup IsOpen="{TemplateBinding IsDropDownOpen}" Placement="Bottom" AllowsTransparency="True"
                     PopupAnimation="Fade" StaysOpen="False" Focusable="False"
                     MinWidth="{TemplateBinding ActualWidth}">
                <Border Background="#161B26" BorderBrush="{StaticResource Line}" BorderThickness="1"
                        CornerRadius="10" Padding="5" Margin="0,6,0,10">
                  <Border.Effect>
                    <DropShadowEffect BlurRadius="20" ShadowDepth="5" Opacity="0.55" Color="#000000"/>
                  </Border.Effect>
                  <ItemsPresenter/>
                </Border>
              </Popup>
            </Grid>
          </ControlTemplate>
        </Setter.Value>
      </Setter>
    </Style>
  </Window.Resources>

  <Border CornerRadius="14" Background="{StaticResource Bg}" BorderBrush="#222838" BorderThickness="1" Margin="12">
    <Border.Effect>
      <DropShadowEffect BlurRadius="26" ShadowDepth="6" Opacity="0.55" Color="#000000"/>
    </Border.Effect>

    <Grid>
      <Grid.ColumnDefinitions>
        <ColumnDefinition Width="330"/>
        <ColumnDefinition Width="*"/>
      </Grid.ColumnDefinitions>

      <!-- ============================ left: identity + live preview ========= -->
      <Border x:Name="Hero" Grid.Column="0" CornerRadius="13,0,0,13">
        <Border.Background>
          <LinearGradientBrush StartPoint="0,0" EndPoint="0.9,1">
            <GradientStop Color="#1A2140" Offset="0"/>
            <GradientStop Color="#121626" Offset="0.55"/>
            <GradientStop Color="#0C0E15" Offset="1"/>
          </LinearGradientBrush>
        </Border.Background>

        <Grid Margin="30,32,28,26">
          <StackPanel VerticalAlignment="Top">
            <Border Width="46" Height="46" CornerRadius="13" HorizontalAlignment="Left">
              <Border.Background>
                <LinearGradientBrush StartPoint="0,0" EndPoint="1,1">
                  <GradientStop Color="#7B93FF" Offset="0"/>
                  <GradientStop Color="#4A63E8" Offset="1"/>
                </LinearGradientBrush>
              </Border.Background>
              <TextBlock Text="K" FontSize="23" FontWeight="Bold" Foreground="White"
                         HorizontalAlignment="Center" VerticalAlignment="Center"/>
            </Border>

            <TextBlock Text="Kotlin Studio" FontSize="20" FontWeight="SemiBold"
                       Foreground="{StaticResource Ink}" Margin="0,18,0,0"/>
            <TextBlock Text="Kotlin projects for VS Code, with an emulator of their own."
                       TextWrapping="Wrap" FontSize="12.5" Foreground="{StaticResource Muted}"
                       Margin="0,7,0,0" LineHeight="19"/>

            <StackPanel Margin="0,28,0,0">
              <StackPanel Orientation="Horizontal" Margin="0,0,0,13">
                <Ellipse Width="6" Height="6" Fill="#5B7CFF" VerticalAlignment="Center" Margin="0,0,11,0"/>
                <TextBlock Text="Compose app, domain, data and tests" FontSize="12"
                           Foreground="#B6BECF" TextWrapping="Wrap" Width="240"/>
              </StackPanel>
              <StackPanel Orientation="Horizontal" Margin="0,0,0,13">
                <Ellipse Width="6" Height="6" Fill="#5B7CFF" VerticalAlignment="Center" Margin="0,0,11,0"/>
                <TextBlock Text="Our emulator: device frame, dp-accurate screen, logcat" FontSize="12"
                           Foreground="#B6BECF" TextWrapping="Wrap" Width="240"/>
              </StackPanel>
              <StackPanel Orientation="Horizontal" Margin="0,0,0,13">
                <Ellipse Width="6" Height="6" Fill="#5B7CFF" VerticalAlignment="Center" Margin="0,0,11,0"/>
                <TextBlock Text="./run dev and ./run --real with a runnable menu" FontSize="12"
                           Foreground="#B6BECF" TextWrapping="Wrap" Width="240"/>
              </StackPanel>
              <StackPanel Orientation="Horizontal">
                <Ellipse Width="6" Height="6" Fill="#5B7CFF" VerticalAlignment="Center" Margin="0,0,11,0"/>
                <TextBlock Text="VS Code tasks and debugging already wired" FontSize="12"
                           Foreground="#B6BECF" TextWrapping="Wrap" Width="240"/>
              </StackPanel>
            </StackPanel>
          </StackPanel>

          <StackPanel VerticalAlignment="Bottom">
            <TextBlock Text="WHAT GETS CREATED" FontSize="9.5" FontWeight="SemiBold"
                       Foreground="{StaticResource Faint}" Margin="2,0,0,7"/>
            <Border Background="#0A0D14" BorderBrush="#1D2432" BorderThickness="1" CornerRadius="9" Padding="13,11">
              <StackPanel>
                <TextBlock x:Name="PreviewFolder" Text="my-app/" FontFamily="Consolas" FontSize="11.5"
                           Foreground="#C7D2FF" TextTrimming="CharacterEllipsis"/>
                <TextBlock x:Name="PreviewPackage" Text="  app/src/main/kotlin/com/example/myapp"
                           FontFamily="Consolas" FontSize="11" Foreground="#7F8BA6"
                           Margin="0,4,0,0" TextTrimming="CharacterEllipsis"/>
                <TextBlock Text="  emulator/  config/  run" FontFamily="Consolas" FontSize="11"
                           Foreground="#7F8BA6" Margin="0,4,0,0"/>
              </StackPanel>
            </Border>
            <TextBlock Text="Kotlin 2.5  &#x00B7;  Compose 1.13  &#x00B7;  Gradle 9.6" FontSize="10"
                       Foreground="{StaticResource Faint}" Margin="2,14,0,0"/>
          </StackPanel>
        </Grid>
      </Border>

      <!-- ============================ right: the form ======================= -->
      <Grid Grid.Column="1">
        <Grid.RowDefinitions>
          <RowDefinition Height="Auto"/>
          <RowDefinition Height="*"/>
        </Grid.RowDefinitions>

        <Grid x:Name="TitleBar" Grid.Row="0" Height="44" Background="Transparent">
          <TextBlock Text="New project" FontSize="11.5" Foreground="{StaticResource Faint}"
                     VerticalAlignment="Center" Margin="30,0,0,0"/>
          <StackPanel Orientation="Horizontal" HorizontalAlignment="Right" VerticalAlignment="Center" Margin="0,0,14,0">
            <Button x:Name="BtnMin" Style="{StaticResource WindowButton}" Content="&#x2013;"/>
            <Button x:Name="BtnClose" Style="{StaticResource WindowButton}" Content="&#x2715;"/>
          </StackPanel>
        </Grid>

        <Grid x:Name="FormView" Grid.Row="1" Margin="30,0,30,24">
          <Grid.RowDefinitions>
            <RowDefinition Height="Auto"/>
            <RowDefinition Height="*"/>
            <RowDefinition Height="Auto"/>
          </Grid.RowDefinitions>

          <StackPanel Grid.Row="0">
            <TextBlock Text="New Kotlin project" FontSize="23" FontWeight="SemiBold" Foreground="{StaticResource Ink}"/>
            <TextBlock Text="Fill in the details and hit Create. The project is born running."
                       FontSize="12.5" Foreground="{StaticResource Muted}" Margin="0,5,0,22"/>

            <Grid Margin="0,0,0,14">
              <Grid.ColumnDefinitions>
                <ColumnDefinition Width="*"/><ColumnDefinition Width="16"/><ColumnDefinition Width="*"/>
              </Grid.ColumnDefinitions>
              <StackPanel Grid.Column="0">
                <TextBlock Style="{StaticResource FieldLabel}" Text="PROJECT NAME"/>
                <TextBox x:Name="TxtName" Text="My App"/>
              </StackPanel>
              <StackPanel Grid.Column="2">
                <TextBlock Style="{StaticResource FieldLabel}" Text="APP DISPLAY NAME"/>
                <TextBox x:Name="TxtLabel" Text="My App"/>
              </StackPanel>
            </Grid>

            <Grid Margin="0,0,0,14">
              <Grid.ColumnDefinitions>
                <ColumnDefinition Width="*"/><ColumnDefinition Width="16"/><ColumnDefinition Width="*"/>
              </Grid.ColumnDefinitions>
              <StackPanel Grid.Column="0">
                <TextBlock Style="{StaticResource FieldLabel}" Text="PACKAGE"/>
                <TextBox x:Name="TxtPackage" Text="com.example.myapp"/>
              </StackPanel>
              <StackPanel Grid.Column="2">
                <TextBlock Style="{StaticResource FieldLabel}" Text="ORGANIZATION"/>
                <TextBox x:Name="TxtOrg" Text=""/>
              </StackPanel>
            </Grid>

            <StackPanel Margin="0,0,0,14">
              <TextBlock Style="{StaticResource FieldLabel}" Text="DESTINATION FOLDER"/>
              <Grid>
                <Grid.ColumnDefinitions>
                  <ColumnDefinition Width="*"/><ColumnDefinition Width="Auto"/>
                </Grid.ColumnDefinitions>
                <TextBox x:Name="TxtDestination" Grid.Column="0"/>
                <Button x:Name="BtnBrowse" Grid.Column="1" Style="{StaticResource Ghost}"
                        Content="Browse" Margin="10,0,0,0" Height="38" FontSize="12"/>
              </Grid>
            </StackPanel>

            <StackPanel Margin="0,0,0,14">
              <TextBlock Style="{StaticResource FieldLabel}" Text="DESCRIPTION"/>
              <TextBox x:Name="TxtDescription" Text="A Kotlin app with an emulator of its own."/>
            </StackPanel>

            <Grid>
              <Grid.ColumnDefinitions>
                <ColumnDefinition Width="*"/><ColumnDefinition Width="16"/><ColumnDefinition Width="*"/>
              </Grid.ColumnDefinitions>
              <Grid Grid.Column="0">
                <Grid.ColumnDefinitions>
                  <ColumnDefinition Width="104"/><ColumnDefinition Width="14"/><ColumnDefinition Width="*"/>
                </Grid.ColumnDefinitions>
                <StackPanel Grid.Column="0">
                  <TextBlock Style="{StaticResource FieldLabel}" Text="VERSION"/>
                  <TextBox x:Name="TxtVersion" Text="1.0.0"/>
                </StackPanel>
                <StackPanel Grid.Column="2">
                  <TextBlock Style="{StaticResource FieldLabel}" Text="JDK TARGET"/>
                  <Border Background="{StaticResource Field}" BorderBrush="{StaticResource Line}"
                          BorderThickness="1" CornerRadius="8" Height="38" Padding="3">
                    <StackPanel Orientation="Horizontal" VerticalAlignment="Center">
                      <RadioButton x:Name="Jdk17" Style="{StaticResource Segment}" GroupName="jdk" Content="17"/>
                      <RadioButton x:Name="Jdk21" Style="{StaticResource Segment}" GroupName="jdk" Content="21" IsChecked="True"/>
                      <RadioButton x:Name="Jdk25" Style="{StaticResource Segment}" GroupName="jdk" Content="25"/>
                    </StackPanel>
                  </Border>
                </StackPanel>
              </Grid>
              <StackPanel Grid.Column="2">
                <TextBlock Style="{StaticResource FieldLabel}" Text="DEFAULT EMULATOR DEVICE"/>
                <ComboBox x:Name="CmbDevice"/>
              </StackPanel>
            </Grid>
          </StackPanel>

          <StackPanel Grid.Row="2">
            <Border Height="1" Background="#1C2230" Margin="0,22,0,16"/>
            <TextBlock Style="{StaticResource FieldLabel}" Text="WHEN DONE"/>
            <Grid Margin="0,4,0,0">
              <Grid.ColumnDefinitions>
                <ColumnDefinition Width="*"/><ColumnDefinition Width="*"/>
              </Grid.ColumnDefinitions>
              <Grid.RowDefinitions>
                <RowDefinition Height="Auto"/><RowDefinition Height="Auto"/>
              </Grid.RowDefinitions>
              <CheckBox x:Name="ChkVsCode" Grid.Row="0" Grid.Column="0"
                        Content="Open the project in VS Code" Margin="0,0,0,12"/>
              <CheckBox x:Name="ChkGit" Grid.Row="0" Grid.Column="1"
                        Content="Initialize a git repository" Margin="0,0,0,12"/>
              <CheckBox x:Name="ChkRun" Grid.Row="1" Grid.Column="0" Grid.ColumnSpan="2"
                        Content="Launch the emulator right away (first run downloads dependencies)"/>
            </Grid>

            <Grid Margin="0,22,0,0">
              <Grid.ColumnDefinitions>
                <ColumnDefinition Width="*"/><ColumnDefinition Width="Auto"/>
              </Grid.ColumnDefinitions>
              <TextBlock x:Name="TxtStatus" Grid.Column="0" Text="" FontSize="11.5" TextWrapping="Wrap"
                         Foreground="{StaticResource Muted}" VerticalAlignment="Center" Margin="2,0,16,0"/>
              <StackPanel Grid.Column="1" Orientation="Horizontal">
                <Button x:Name="BtnCancel" Style="{StaticResource Ghost}" Content="Cancel" Margin="0,0,10,0"/>
                <Button x:Name="BtnCreate" Style="{StaticResource Primary}" Content="Create project"/>
              </StackPanel>
            </Grid>
          </StackPanel>
        </Grid>

        <!-- ============================ right: done view ===================== -->
        <Grid x:Name="DoneView" Grid.Row="1" Margin="30,0,30,24" Visibility="Collapsed">
          <Grid.RowDefinitions>
            <RowDefinition Height="*"/>
            <RowDefinition Height="Auto"/>
          </Grid.RowDefinitions>

          <StackPanel Grid.Row="0" VerticalAlignment="Center">
            <Border Width="58" Height="58" CornerRadius="17" HorizontalAlignment="Left" Background="#17331F">
              <Path Data="M 0,8 L 7,15 L 20,1" Stroke="#3DD68C" StrokeThickness="3"
                    StrokeEndLineCap="Round" StrokeStartLineCap="Round" StrokeLineJoin="Round"
                    HorizontalAlignment="Center" VerticalAlignment="Center"/>
            </Border>

            <TextBlock x:Name="DoneTitle" Text="Project created" FontSize="23" FontWeight="SemiBold"
                       Foreground="{StaticResource Ink}" Margin="0,20,0,0"/>
            <TextBlock x:Name="DoneSubtitle" Text="" FontSize="12.5" Foreground="{StaticResource Muted}" Margin="0,6,0,0"/>

            <Border Background="#0A0D14" BorderBrush="#1D2432" BorderThickness="1" CornerRadius="10"
                    Padding="15,13" Margin="0,22,0,0">
              <StackPanel>
                <TextBlock Text="LOCATION" FontSize="9.5" FontWeight="SemiBold" Foreground="{StaticResource Faint}"/>
                <TextBlock x:Name="DonePath" Text="" FontFamily="Consolas" FontSize="12"
                           Foreground="#C7D2FF" Margin="0,6,0,0" TextWrapping="Wrap"/>
                <TextBlock Text="NEXT" FontSize="9.5" FontWeight="SemiBold"
                           Foreground="{StaticResource Faint}" Margin="0,16,0,0"/>
                <TextBlock x:Name="DoneNext" FontFamily="Consolas" FontSize="12" Foreground="#9AA6C2"
                           Margin="0,6,0,0" TextWrapping="Wrap"
                           Text="run dev          open the emulator&#x0a;run --real       production environment&#x0a;run --list       every runnable"/>
              </StackPanel>
            </Border>
          </StackPanel>

          <StackPanel Grid.Row="1" Orientation="Horizontal" HorizontalAlignment="Right" Margin="0,22,0,0">
            <Button x:Name="BtnOpenFolder" Style="{StaticResource Ghost}" Content="Open folder" Margin="0,0,10,0"/>
            <Button x:Name="BtnOpenCode" Style="{StaticResource Ghost}" Content="Open in VS Code" Margin="0,0,10,0"/>
            <Button x:Name="BtnRunEmulator" Style="{StaticResource Primary}" Content="Run the emulator"/>
          </StackPanel>
        </Grid>
      </Grid>
    </Grid>
  </Border>
</Window>
'@

# -------------------------------------------------------------------- window

# WPF needs a single-threaded apartment; powershell.exe gives us one by default, but a
# host started with -MTA would fail on ShowDialog.
if ([Threading.Thread]::CurrentThread.GetApartmentState() -ne 'STA') {
    $relaunch = @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-STA', '-File', $PSCommandPath)
    if ($BaseFolder) { $relaunch += @('-BaseFolder', $BaseFolder) }
    Start-Process powershell -ArgumentList $relaunch
    return
}

$window = [Windows.Markup.XamlReader]::Load((New-Object Xml.XmlNodeReader ([xml]$Xaml)))

function Ctl($name) { $window.FindName($name) }

$titleBar      = Ctl 'TitleBar'
$hero          = Ctl 'Hero'
$btnMin        = Ctl 'BtnMin'
$btnClose      = Ctl 'BtnClose'
$txtName       = Ctl 'TxtName'
$txtLabel      = Ctl 'TxtLabel'
$txtPackage    = Ctl 'TxtPackage'
$txtOrg        = Ctl 'TxtOrg'
$txtDestination = Ctl 'TxtDestination'
$btnBrowse     = Ctl 'BtnBrowse'
$txtDescription = Ctl 'TxtDescription'
$txtVersion    = Ctl 'TxtVersion'
$jdk17         = Ctl 'Jdk17'
$jdk21         = Ctl 'Jdk21'
$jdk25         = Ctl 'Jdk25'
$cmbDevice     = Ctl 'CmbDevice'
$chkVsCode     = Ctl 'ChkVsCode'
$chkGit        = Ctl 'ChkGit'
$chkRun        = Ctl 'ChkRun'
$txtStatus     = Ctl 'TxtStatus'
$btnCancel     = Ctl 'BtnCancel'
$btnCreate     = Ctl 'BtnCreate'
$formView      = Ctl 'FormView'
$doneView      = Ctl 'DoneView'
$doneSubtitle  = Ctl 'DoneSubtitle'
$donePath      = Ctl 'DonePath'
$btnOpenFolder = Ctl 'BtnOpenFolder'
$btnOpenCode   = Ctl 'BtnOpenCode'
$btnRunEmulator = Ctl 'BtnRunEmulator'
$previewFolder = Ctl 'PreviewFolder'
$previewPackage = Ctl 'PreviewPackage'

$BrushMuted = $window.FindResource('Muted')
$BrushBad = $window.FindResource('Bad')
$BrushGood = $window.FindResource('Good')

foreach ($label in $Devices.Values) { [void]$cmbDevice.Items.Add($label) }
$cmbDevice.SelectedIndex = 0

$txtDestination.Text = Join-Path $BaseFolder 'my-app'

$hasVsCode = [bool](Get-Command code -ErrorAction SilentlyContinue)
$hasGit = [bool](Get-Command git -ErrorAction SilentlyContinue)
$chkVsCode.IsChecked = $hasVsCode
$chkVsCode.IsEnabled = $hasVsCode
$chkGit.IsChecked = $hasGit
$chkGit.IsEnabled = $hasGit

$script:packageTouched = $false
$script:destinationTouched = $false
$script:labelTouched = $false
$script:createdPath = $null

# ------------------------------------------------------------------ behavior

function Status([string]$text, $brush) {
    $txtStatus.Text = $text
    $txtStatus.Foreground = $brush
}

function UpdatePreview {
    $slug = ToSlug $txtName.Text
    $previewFolder.Text = "$slug/"
    $packagePath = ($txtPackage.Text.Trim() -replace '\.', '/')
    $previewPackage.Text = "  app/src/main/kotlin/$packagePath"
}

$titleBar.Add_MouseLeftButtonDown({ $window.DragMove() })
$hero.Add_MouseLeftButtonDown({ $window.DragMove() })
$btnMin.Add_Click({ $window.WindowState = 'Minimized' })
$btnClose.Add_Click({ $window.Close() })
$btnCancel.Add_Click({ $window.Close() })
$window.Add_KeyDown({ if ($_.Key -eq 'Escape') { $window.Close() } })

# Until the user edits them by hand, package, folder and display name follow the name.
$txtPackage.Add_TextChanged({
    if ($txtPackage.IsKeyboardFocused) { $script:packageTouched = $true }
    UpdatePreview
})
$txtDestination.Add_TextChanged({ if ($txtDestination.IsKeyboardFocused) { $script:destinationTouched = $true } })
$txtLabel.Add_TextChanged({ if ($txtLabel.IsKeyboardFocused) { $script:labelTouched = $true } })

$txtName.Add_TextChanged({
    $slug = ToSlug $txtName.Text
    if (-not $script:packageTouched) {
        $txtPackage.Text = 'com.example.' + ($slug -replace '-', '')
    }
    if (-not $script:destinationTouched) {
        $txtDestination.Text = Join-Path $BaseFolder $slug
    }
    if (-not $script:labelTouched) {
        $txtLabel.Text = $txtName.Text
    }
    UpdatePreview
})

$btnBrowse.Add_Click({
    $dialog = New-Object System.Windows.Forms.FolderBrowserDialog
    $dialog.Description = 'Where to create the project'
    $dialog.SelectedPath = $BaseFolder
    if ($dialog.ShowDialog() -eq [System.Windows.Forms.DialogResult]::OK) {
        $txtDestination.Text = Join-Path $dialog.SelectedPath (ToSlug $txtName.Text)
        $script:destinationTouched = $true
    }
})

function SelectedJdk {
    if ($jdk17.IsChecked) { return '17' }
    if ($jdk25.IsChecked) { return '25' }
    return '21'
}

function Validate {
    if ([string]::IsNullOrWhiteSpace($txtName.Text)) { return 'Enter the project name.' }
    if ($txtPackage.Text -notmatch '^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$') {
        return 'Invalid package. Use lowercase and at least two parts: com.example.myapp'
    }
    if ([string]::IsNullOrWhiteSpace($txtDestination.Text)) { return 'Choose the destination folder.' }
    if ($txtVersion.Text -notmatch '^\d+(\.\d+){0,3}$') { return 'Invalid version. Use something like 1.0.0' }
    return $null
}

UpdatePreview

$btnCreate.Add_Click({
    $problem = Validate
    if ($problem) {
        Status $problem $BrushBad
        return
    }

    $destination = $txtDestination.Text.Trim()
    $force = $false
    if ((Test-Path $destination) -and @(Get-ChildItem -Path $destination -Force).Count -gt 0) {
        $answer = [System.Windows.MessageBox]::Show(
            "This folder already exists and has files in it:`n`n$destination`n`nOverwrite?",
            'Folder is not empty', 'YesNo', 'Warning')
        if ($answer -ne 'Yes') { return }
        $force = $true
    }

    $btnCreate.IsEnabled = $false
    Status 'Writing the project files...' $BrushMuted
    # Let WPF paint the new state before the generator blocks the thread.
    $window.Dispatcher.Invoke([Action] {}, [Windows.Threading.DispatcherPriority]::Render)

    $deviceId = @($Devices.Keys)[$cmbDevice.SelectedIndex]
    $label = if ([string]::IsNullOrWhiteSpace($txtLabel.Text)) { $txtName.Text } else { $txtLabel.Text }

    try {
        $parameters = @{
            Name        = $txtName.Text.Trim()
            Package     = $txtPackage.Text.Trim()
            Destination = $destination
            Description = $txtDescription.Text.Trim()
            Version     = $txtVersion.Text.Trim()
            Org         = $txtOrg.Text.Trim()
            Jdk         = SelectedJdk
            Device      = $deviceId
            Label       = $label.Trim()
            Quiet       = $true
        }
        if ($force) { $parameters['Force'] = $true }

        $result = & $Generator @parameters
    } catch {
        $btnCreate.IsEnabled = $true
        Status "Failed: $($_.Exception.Message)" $BrushBad
        return
    }

    $script:createdPath = $result.Path

    if ($chkGit.IsChecked -and $chkGit.IsEnabled) {
        try {
            Push-Location $destination
            git init -q 2>$null | Out-Null
            git add -A 2>$null | Out-Null
            git -c user.email=kotlin@studio -c user.name="Kotlin Studio" commit -q -m "Initial project generated by Kotlin Studio" 2>$null | Out-Null
        } catch {
            # The repository is a convenience, not a requirement: failing here does not
            # invalidate the generated project.
        } finally {
            Pop-Location
        }
    }

    if ($chkVsCode.IsChecked -and $chkVsCode.IsEnabled) {
        Start-Process -FilePath 'cmd.exe' -ArgumentList '/c', 'code', '.' -WorkingDirectory $destination -WindowStyle Hidden
    }

    if ($chkRun.IsChecked) {
        Start-Process -FilePath 'cmd.exe' -ArgumentList '/k', 'run.bat dev -r emulator' -WorkingDirectory $destination
    }

    $doneSubtitle.Text = "$($result.Files) files written for $($result.Name) - package $($result.Package)."
    $donePath.Text = $result.Path
    $formView.Visibility = 'Collapsed'
    $doneView.Visibility = 'Visible'
    $btnRunEmulator.Focus()
})

$btnOpenFolder.Add_Click({
    if ($script:createdPath) { Start-Process explorer.exe $script:createdPath }
})

$btnOpenCode.Add_Click({
    if ($script:createdPath) {
        Start-Process -FilePath 'cmd.exe' -ArgumentList '/c', 'code', '.' -WorkingDirectory $script:createdPath -WindowStyle Hidden
    }
})

$btnRunEmulator.Add_Click({
    if ($script:createdPath) {
        Start-Process -FilePath 'cmd.exe' -ArgumentList '/k', 'run.bat dev -r emulator' -WorkingDirectory $script:createdPath
    }
    $window.Close()
})

$window.Add_ContentRendered({
    $txtName.Focus()
    $txtName.SelectAll()
})

[void]$window.ShowDialog()
