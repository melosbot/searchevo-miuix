package com.searchevo.miuix.ui.components

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Abstract
import top.yukonga.miuix.kmp.icon.symbol.Ac
import top.yukonga.miuix.kmp.icon.symbol.AccessControl
import top.yukonga.miuix.kmp.icon.symbol.AccountsSync
import top.yukonga.miuix.kmp.icon.symbol.Activity
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.AddBookmark
import top.yukonga.miuix.kmp.icon.symbol.AddCircle
import top.yukonga.miuix.kmp.icon.symbol.AddDescription
import top.yukonga.miuix.kmp.icon.symbol.AddFolder
import top.yukonga.miuix.kmp.icon.symbol.AddImage
import top.yukonga.miuix.kmp.icon.symbol.AddMarker
import top.yukonga.miuix.kmp.icon.symbol.AddMarkerFill
import top.yukonga.miuix.kmp.icon.symbol.AddSetCircleBottom
import top.yukonga.miuix.kmp.icon.symbol.AddWindow
import top.yukonga.miuix.kmp.icon.symbol.Address
import top.yukonga.miuix.kmp.icon.symbol.AfterSalesPolicy
import top.yukonga.miuix.kmp.icon.symbol.Ai
import top.yukonga.miuix.kmp.icon.symbol.AiCall
import top.yukonga.miuix.kmp.icon.symbol.AiImageGeneration
import top.yukonga.miuix.kmp.icon.symbol.AiScan
import top.yukonga.miuix.kmp.icon.symbol.AiSearch
import top.yukonga.miuix.kmp.icon.symbol.AiSummary
import top.yukonga.miuix.kmp.icon.symbol.AiVideoGeneration
import top.yukonga.miuix.kmp.icon.symbol.AiWriting
import top.yukonga.miuix.kmp.icon.symbol.AirQualityExcellentGood
import top.yukonga.miuix.kmp.icon.symbol.AirQualityHeavilyPolluted
import top.yukonga.miuix.kmp.icon.symbol.AirQualitySlightlyPolluted
import top.yukonga.miuix.kmp.icon.symbol.AirplaneMode
import top.yukonga.miuix.kmp.icon.symbol.Alarm
import top.yukonga.miuix.kmp.icon.symbol.AlarmMuted
import top.yukonga.miuix.kmp.icon.symbol.Album1
import top.yukonga.miuix.kmp.icon.symbol.Album2
import top.yukonga.miuix.kmp.icon.symbol.AlertCenter
import top.yukonga.miuix.kmp.icon.symbol.AlipaySecurityCheck
import top.yukonga.miuix.kmp.icon.symbol.All
import top.yukonga.miuix.kmp.icon.symbol.AllPhotos
import top.yukonga.miuix.kmp.icon.symbol.AllSdCardData
import top.yukonga.miuix.kmp.icon.symbol.AlwaysOnDisplay
import top.yukonga.miuix.kmp.icon.symbol.Android
import top.yukonga.miuix.kmp.icon.symbol.AndroidAccessibilitySuite
import top.yukonga.miuix.kmp.icon.symbol.Annotation
import top.yukonga.miuix.kmp.icon.symbol.AnnotationSettings
import top.yukonga.miuix.kmp.icon.symbol.AnomalyDetection
import top.yukonga.miuix.kmp.icon.symbol.AnomalyDetectionRepair
import top.yukonga.miuix.kmp.icon.symbol.Answer
import top.yukonga.miuix.kmp.icon.symbol.AnswerFill
import top.yukonga.miuix.kmp.icon.symbol.AntiTracking
import top.yukonga.miuix.kmp.icon.symbol.AppClone
import top.yukonga.miuix.kmp.icon.symbol.AppData
import top.yukonga.miuix.kmp.icon.symbol.AppDataCleanup
import top.yukonga.miuix.kmp.icon.symbol.AppIntelligentPowerSaving
import top.yukonga.miuix.kmp.icon.symbol.AppLock
import top.yukonga.miuix.kmp.icon.symbol.AppPermissionManagement
import top.yukonga.miuix.kmp.icon.symbol.AppRecording
import top.yukonga.miuix.kmp.icon.symbol.AppReset
import top.yukonga.miuix.kmp.icon.symbol.AppSettings
import top.yukonga.miuix.kmp.icon.symbol.AppSpecialCleanup
import top.yukonga.miuix.kmp.icon.symbol.AppUninstall
import top.yukonga.miuix.kmp.icon.symbol.AppUpdate
import top.yukonga.miuix.kmp.icon.symbol.AreaConversion
import top.yukonga.miuix.kmp.icon.symbol.ArrivedAtLocation
import top.yukonga.miuix.kmp.icon.symbol.ArrowDown
import top.yukonga.miuix.kmp.icon.symbol.ArrowLeft
import top.yukonga.miuix.kmp.icon.symbol.ArrowRight
import top.yukonga.miuix.kmp.icon.symbol.Attachment
import top.yukonga.miuix.kmp.icon.symbol.Audio
import top.yukonga.miuix.kmp.icon.symbol.AuthenticityCheck
import top.yukonga.miuix.kmp.icon.symbol.AutoBrightness
import top.yukonga.miuix.kmp.icon.symbol.AutoBrightnessControlCenter
import top.yukonga.miuix.kmp.icon.symbol.AutomaticTask
import top.yukonga.miuix.kmp.icon.symbol.Awareness
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Background
import top.yukonga.miuix.kmp.icon.symbol.Backspace
import top.yukonga.miuix.kmp.icon.symbol.BackspaceFill
import top.yukonga.miuix.kmp.icon.symbol.Backup
import top.yukonga.miuix.kmp.icon.symbol.BackupData
import top.yukonga.miuix.kmp.icon.symbol.BackupFill
import top.yukonga.miuix.kmp.icon.symbol.BankCard
import top.yukonga.miuix.kmp.icon.symbol.BankCardFill
import top.yukonga.miuix.kmp.icon.symbol.Battery
import top.yukonga.miuix.kmp.icon.symbol.BatteryLine
import top.yukonga.miuix.kmp.icon.symbol.BatteryNew100Charging
import top.yukonga.miuix.kmp.icon.symbol.BatteryNew100Normal
import top.yukonga.miuix.kmp.icon.symbol.BatteryNew10Charging
import top.yukonga.miuix.kmp.icon.symbol.BatteryNew10Normal
import top.yukonga.miuix.kmp.icon.symbol.BatteryNew20Charging
import top.yukonga.miuix.kmp.icon.symbol.BatteryNew20Normal
import top.yukonga.miuix.kmp.icon.symbol.BatteryNew30Charging
import top.yukonga.miuix.kmp.icon.symbol.BatteryNew30Normal
import top.yukonga.miuix.kmp.icon.symbol.BatteryNew40Charging
import top.yukonga.miuix.kmp.icon.symbol.BatteryNew40Normal
import top.yukonga.miuix.kmp.icon.symbol.BatteryNew50Charging
import top.yukonga.miuix.kmp.icon.symbol.BatteryNew50Normal
import top.yukonga.miuix.kmp.icon.symbol.BatteryNew60Charging
import top.yukonga.miuix.kmp.icon.symbol.BatteryNew60Normal
import top.yukonga.miuix.kmp.icon.symbol.BatteryNew70Charging
import top.yukonga.miuix.kmp.icon.symbol.BatteryNew70Normal
import top.yukonga.miuix.kmp.icon.symbol.BatteryNew80Charging
import top.yukonga.miuix.kmp.icon.symbol.BatteryNew80Normal
import top.yukonga.miuix.kmp.icon.symbol.BatteryNew90Charging
import top.yukonga.miuix.kmp.icon.symbol.BatteryNew90Normal
import top.yukonga.miuix.kmp.icon.symbol.BatteryPowerSavingMode
import top.yukonga.miuix.kmp.icon.symbol.BatteryProtection
import top.yukonga.miuix.kmp.icon.symbol.BeastMode
import top.yukonga.miuix.kmp.icon.symbol.BillBankStatement
import top.yukonga.miuix.kmp.icon.symbol.BiologicalDisasters
import top.yukonga.miuix.kmp.icon.symbol.Blacklist
import top.yukonga.miuix.kmp.icon.symbol.BlacklistFill
import top.yukonga.miuix.kmp.icon.symbol.BlinkingPrompt
import top.yukonga.miuix.kmp.icon.symbol.Blizzard
import top.yukonga.miuix.kmp.icon.symbol.BlockReject
import top.yukonga.miuix.kmp.icon.symbol.Blocklist
import top.yukonga.miuix.kmp.icon.symbol.Bluetooth
import top.yukonga.miuix.kmp.icon.symbol.BluetoothConnected
import top.yukonga.miuix.kmp.icon.symbol.BluetoothHeadphones
import top.yukonga.miuix.kmp.icon.symbol.BluetoothMediaDevice
import top.yukonga.miuix.kmp.icon.symbol.BluetoothTransfer
import top.yukonga.miuix.kmp.icon.symbol.BmiCalculator
import top.yukonga.miuix.kmp.icon.symbol.BodySensor
import top.yukonga.miuix.kmp.icon.symbol.Bold
import top.yukonga.miuix.kmp.icon.symbol.Book
import top.yukonga.miuix.kmp.icon.symbol.BookCourseSchedule
import top.yukonga.miuix.kmp.icon.symbol.Bookmark
import top.yukonga.miuix.kmp.icon.symbol.BookmarkFill
import top.yukonga.miuix.kmp.icon.symbol.Bookmarked
import top.yukonga.miuix.kmp.icon.symbol.BorderlessCanvas
import top.yukonga.miuix.kmp.icon.symbol.BottomSplitScreen1
import top.yukonga.miuix.kmp.icon.symbol.BottomSplitScreen2
import top.yukonga.miuix.kmp.icon.symbol.BrowsingHistory
import top.yukonga.miuix.kmp.icon.symbol.BurstShot
import top.yukonga.miuix.kmp.icon.symbol.Bus
import top.yukonga.miuix.kmp.icon.symbol.Calculator
import top.yukonga.miuix.kmp.icon.symbol.CallHistory
import top.yukonga.miuix.kmp.icon.symbol.CallOutMenu
import top.yukonga.miuix.kmp.icon.symbol.CallRecording
import top.yukonga.miuix.kmp.icon.symbol.Calories
import top.yukonga.miuix.kmp.icon.symbol.Camera1
import top.yukonga.miuix.kmp.icon.symbol.Camera2
import top.yukonga.miuix.kmp.icon.symbol.CameraMode
import top.yukonga.miuix.kmp.icon.symbol.CameraPhone
import top.yukonga.miuix.kmp.icon.symbol.Car
import top.yukonga.miuix.kmp.icon.symbol.CarCrashDetection
import top.yukonga.miuix.kmp.icon.symbol.Card12
import top.yukonga.miuix.kmp.icon.symbol.Card1SelectedPlus
import top.yukonga.miuix.kmp.icon.symbol.Card22
import top.yukonga.miuix.kmp.icon.symbol.Card2SelectedPlus
import top.yukonga.miuix.kmp.icon.symbol.Carrier
import top.yukonga.miuix.kmp.icon.symbol.CenterAlign
import top.yukonga.miuix.kmp.icon.symbol.CharacterReference
import top.yukonga.miuix.kmp.icon.symbol.ChargingCase
import top.yukonga.miuix.kmp.icon.symbol.ChatInformation
import top.yukonga.miuix.kmp.icon.symbol.CheckmarkWithCircleBottom
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Child
import top.yukonga.miuix.kmp.icon.symbol.ChildSafetyMode
import top.yukonga.miuix.kmp.icon.symbol.CinematicEffect
import top.yukonga.miuix.kmp.icon.symbol.CircleSearch
import top.yukonga.miuix.kmp.icon.symbol.Cleanup
import top.yukonga.miuix.kmp.icon.symbol.Clear
import top.yukonga.miuix.kmp.icon.symbol.ClippingBoard
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Close2
import top.yukonga.miuix.kmp.icon.symbol.Close3
import top.yukonga.miuix.kmp.icon.symbol.CloseRecording
import top.yukonga.miuix.kmp.icon.symbol.CloseSetCircleBottom
import top.yukonga.miuix.kmp.icon.symbol.CloseVideo
import top.yukonga.miuix.kmp.icon.symbol.CloudCloudDrive
import top.yukonga.miuix.kmp.icon.symbol.CloudDownload
import top.yukonga.miuix.kmp.icon.symbol.CloudFill
import top.yukonga.miuix.kmp.icon.symbol.CloudService
import top.yukonga.miuix.kmp.icon.symbol.ColdWave
import top.yukonga.miuix.kmp.icon.symbol.CollapseList
import top.yukonga.miuix.kmp.icon.symbol.ColorFilter
import top.yukonga.miuix.kmp.icon.symbol.ColorPicker
import top.yukonga.miuix.kmp.icon.symbol.CombinationPassword
import top.yukonga.miuix.kmp.icon.symbol.Community
import top.yukonga.miuix.kmp.icon.symbol.Compass
import top.yukonga.miuix.kmp.icon.symbol.Compress
import top.yukonga.miuix.kmp.icon.symbol.CompressedFile
import top.yukonga.miuix.kmp.icon.symbol.Computer
import top.yukonga.miuix.kmp.icon.symbol.ComputerBackupRestore
import top.yukonga.miuix.kmp.icon.symbol.ComputingPowerSharing
import top.yukonga.miuix.kmp.icon.symbol.Concise
import top.yukonga.miuix.kmp.icon.symbol.ConnectionSpeed
import top.yukonga.miuix.kmp.icon.symbol.Contacts
import top.yukonga.miuix.kmp.icon.symbol.ContactsBook
import top.yukonga.miuix.kmp.icon.symbol.ContactsCircle
import top.yukonga.miuix.kmp.icon.symbol.ControlCenter
import top.yukonga.miuix.kmp.icon.symbol.ControllerBatteryLevel
import top.yukonga.miuix.kmp.icon.symbol.ConversationCallLog
import top.yukonga.miuix.kmp.icon.symbol.Convert
import top.yukonga.miuix.kmp.icon.symbol.ConvertFile
import top.yukonga.miuix.kmp.icon.symbol.ConvertToGif
import top.yukonga.miuix.kmp.icon.symbol.CoolFeatures
import top.yukonga.miuix.kmp.icon.symbol.CoolingFan
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.CopyEditPoint
import top.yukonga.miuix.kmp.icon.symbol.Coupon
import top.yukonga.miuix.kmp.icon.symbol.CoverDisplay
import top.yukonga.miuix.kmp.icon.symbol.Create
import top.yukonga.miuix.kmp.icon.symbol.CreditSelection
import top.yukonga.miuix.kmp.icon.symbol.Currency
import top.yukonga.miuix.kmp.icon.symbol.CurrencyConversion
import top.yukonga.miuix.kmp.icon.symbol.Custom
import top.yukonga.miuix.kmp.icon.symbol.Cut
import top.yukonga.miuix.kmp.icon.symbol.Cutout
import top.yukonga.miuix.kmp.icon.symbol.Cycle
import top.yukonga.miuix.kmp.icon.symbol.Cycling
import top.yukonga.miuix.kmp.icon.symbol.DailySelection
import top.yukonga.miuix.kmp.icon.symbol.Data
import top.yukonga.miuix.kmp.icon.symbol.Date
import top.yukonga.miuix.kmp.icon.symbol.DecorationMaintenance
import top.yukonga.miuix.kmp.icon.symbol.DecreaseIndent
import top.yukonga.miuix.kmp.icon.symbol.DeepCleanup
import top.yukonga.miuix.kmp.icon.symbol.DeepThinking
import top.yukonga.miuix.kmp.icon.symbol.DefenseGuide
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.DeletedApps
import top.yukonga.miuix.kmp.icon.symbol.DenseFog
import top.yukonga.miuix.kmp.icon.symbol.Desktop
import top.yukonga.miuix.kmp.icon.symbol.Device
import top.yukonga.miuix.kmp.icon.symbol.DeviceMigration
import top.yukonga.miuix.kmp.icon.symbol.Dialer
import top.yukonga.miuix.kmp.icon.symbol.DigitalStatistics
import top.yukonga.miuix.kmp.icon.symbol.Disconnect
import top.yukonga.miuix.kmp.icon.symbol.Discount
import top.yukonga.miuix.kmp.icon.symbol.Dislike
import top.yukonga.miuix.kmp.icon.symbol.DislikeSelected
import top.yukonga.miuix.kmp.icon.symbol.DisplayBrightness
import top.yukonga.miuix.kmp.icon.symbol.Divide
import top.yukonga.miuix.kmp.icon.symbol.Divider
import top.yukonga.miuix.kmp.icon.symbol.DoNotDisturbModeMoon
import top.yukonga.miuix.kmp.icon.symbol.Document
import top.yukonga.miuix.kmp.icon.symbol.DocumentSummary
import top.yukonga.miuix.kmp.icon.symbol.Dolby
import top.yukonga.miuix.kmp.icon.symbol.Doodle
import top.yukonga.miuix.kmp.icon.symbol.DoodlePen
import top.yukonga.miuix.kmp.icon.symbol.Down
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.Draw
import top.yukonga.miuix.kmp.icon.symbol.DrawerListHandle
import top.yukonga.miuix.kmp.icon.symbol.Drought
import top.yukonga.miuix.kmp.icon.symbol.DualWiFiAcceleration
import top.yukonga.miuix.kmp.icon.symbol.DuplicateFileCompression
import top.yukonga.miuix.kmp.icon.symbol.ECard
import top.yukonga.miuix.kmp.icon.symbol.ESim
import top.yukonga.miuix.kmp.icon.symbol.EarphoneBatteryLevel
import top.yukonga.miuix.kmp.icon.symbol.Earphones
import top.yukonga.miuix.kmp.icon.symbol.EarphonesDisabled
import top.yukonga.miuix.kmp.icon.symbol.EarphonesWithMicrophone
import top.yukonga.miuix.kmp.icon.symbol.EarthquakeWarning
import top.yukonga.miuix.kmp.icon.symbol.EarthquakeWarningBadge
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.EditSelection
import top.yukonga.miuix.kmp.icon.symbol.EditSubtitle
import top.yukonga.miuix.kmp.icon.symbol.EducationTraining
import top.yukonga.miuix.kmp.icon.symbol.Email
import top.yukonga.miuix.kmp.icon.symbol.EmergencyAlertAssistance
import top.yukonga.miuix.kmp.icon.symbol.Equals
import top.yukonga.miuix.kmp.icon.symbol.Error1
import top.yukonga.miuix.kmp.icon.symbol.Error2
import top.yukonga.miuix.kmp.icon.symbol.ErrorCorrection
import top.yukonga.miuix.kmp.icon.symbol.EvenNumberLicensePlateRestriction
import top.yukonga.miuix.kmp.icon.symbol.Expand
import top.yukonga.miuix.kmp.icon.symbol.ExpandLess
import top.yukonga.miuix.kmp.icon.symbol.ExpandList
import top.yukonga.miuix.kmp.icon.symbol.ExpandMore1
import top.yukonga.miuix.kmp.icon.symbol.ExpandMore2
import top.yukonga.miuix.kmp.icon.symbol.ExpandSetCircleBottom
import top.yukonga.miuix.kmp.icon.symbol.ExpressDelivery
import top.yukonga.miuix.kmp.icon.symbol.ExpressDeliveryTakeout
import top.yukonga.miuix.kmp.icon.symbol.Extend
import top.yukonga.miuix.kmp.icon.symbol.Extract
import top.yukonga.miuix.kmp.icon.symbol.EyeProtection
import top.yukonga.miuix.kmp.icon.symbol.EyeProtectionFill
import top.yukonga.miuix.kmp.icon.symbol.Face
import top.yukonga.miuix.kmp.icon.symbol.FaceId
import top.yukonga.miuix.kmp.icon.symbol.Facebook
import top.yukonga.miuix.kmp.icon.symbol.FamilyGuardian
import top.yukonga.miuix.kmp.icon.symbol.FamilySecurity
import top.yukonga.miuix.kmp.icon.symbol.FastCharging
import top.yukonga.miuix.kmp.icon.symbol.FastChargingInProgress
import top.yukonga.miuix.kmp.icon.symbol.FastForward
import top.yukonga.miuix.kmp.icon.symbol.Favorites
import top.yukonga.miuix.kmp.icon.symbol.FavoritesFill
import top.yukonga.miuix.kmp.icon.symbol.Feedback1
import top.yukonga.miuix.kmp.icon.symbol.Feedback2
import top.yukonga.miuix.kmp.icon.symbol.FifthGenerationFill
import top.yukonga.miuix.kmp.icon.symbol.FifthGenerationLine
import top.yukonga.miuix.kmp.icon.symbol.File
import top.yukonga.miuix.kmp.icon.symbol.FileClose
import top.yukonga.miuix.kmp.icon.symbol.FileDownloads
import top.yukonga.miuix.kmp.icon.symbol.FileFill
import top.yukonga.miuix.kmp.icon.symbol.FilePackage
import top.yukonga.miuix.kmp.icon.symbol.Filter
import top.yukonga.miuix.kmp.icon.symbol.Financial
import top.yukonga.miuix.kmp.icon.symbol.FindDevice
import top.yukonga.miuix.kmp.icon.symbol.FindFile
import top.yukonga.miuix.kmp.icon.symbol.FindGames
import top.yukonga.miuix.kmp.icon.symbol.FindText
import top.yukonga.miuix.kmp.icon.symbol.Fingerprint
import top.yukonga.miuix.kmp.icon.symbol.FitToScreen
import top.yukonga.miuix.kmp.icon.symbol.FitToSize
import top.yukonga.miuix.kmp.icon.symbol.Flashlight
import top.yukonga.miuix.kmp.icon.symbol.FlashlightFill
import top.yukonga.miuix.kmp.icon.symbol.FlipPhone
import top.yukonga.miuix.kmp.icon.symbol.FlipRight
import top.yukonga.miuix.kmp.icon.symbol.FocusMode
import top.yukonga.miuix.kmp.icon.symbol.FocusModeFill
import top.yukonga.miuix.kmp.icon.symbol.Folder
import top.yukonga.miuix.kmp.icon.symbol.FolderFill
import top.yukonga.miuix.kmp.icon.symbol.FoldingScreenMyDevice
import top.yukonga.miuix.kmp.icon.symbol.FontSizeWeight
import top.yukonga.miuix.kmp.icon.symbol.ForceCleanup
import top.yukonga.miuix.kmp.icon.symbol.ForestDisasters
import top.yukonga.miuix.kmp.icon.symbol.Forward
import top.yukonga.miuix.kmp.icon.symbol.FreezePanes
import top.yukonga.miuix.kmp.icon.symbol.FrequentlyUsed
import top.yukonga.miuix.kmp.icon.symbol.Friendly
import top.yukonga.miuix.kmp.icon.symbol.Frost
import top.yukonga.miuix.kmp.icon.symbol.FullScreen
import top.yukonga.miuix.kmp.icon.symbol.Gale
import top.yukonga.miuix.kmp.icon.symbol.GameConsole
import top.yukonga.miuix.kmp.icon.symbol.GeneratePdf
import top.yukonga.miuix.kmp.icon.symbol.GeologicalDisasters
import top.yukonga.miuix.kmp.icon.symbol.GesturePassword
import top.yukonga.miuix.kmp.icon.symbol.GetEarthquakeInfo
import top.yukonga.miuix.kmp.icon.symbol.Gif
import top.yukonga.miuix.kmp.icon.symbol.Gift
import top.yukonga.miuix.kmp.icon.symbol.Glasses
import top.yukonga.miuix.kmp.icon.symbol.GlobalVpn
import top.yukonga.miuix.kmp.icon.symbol.Google
import top.yukonga.miuix.kmp.icon.symbol.GoogleLens
import top.yukonga.miuix.kmp.icon.symbol.GridView
import top.yukonga.miuix.kmp.icon.symbol.Gst
import top.yukonga.miuix.kmp.icon.symbol.Hail
import top.yukonga.miuix.kmp.icon.symbol.HandwritingCalculator
import top.yukonga.miuix.kmp.icon.symbol.HangUp
import top.yukonga.miuix.kmp.icon.symbol.HapticIntensity
import top.yukonga.miuix.kmp.icon.symbol.Harassment
import top.yukonga.miuix.kmp.icon.symbol.HarassmentBlocking
import top.yukonga.miuix.kmp.icon.symbol.Hd
import top.yukonga.miuix.kmp.icon.symbol.HdCalling
import top.yukonga.miuix.kmp.icon.symbol.Heading1
import top.yukonga.miuix.kmp.icon.symbol.Heading2
import top.yukonga.miuix.kmp.icon.symbol.Heading3
import top.yukonga.miuix.kmp.icon.symbol.HealthyPhoneUsage
import top.yukonga.miuix.kmp.icon.symbol.HearingAid
import top.yukonga.miuix.kmp.icon.symbol.HeavyPrecipitationOccurring
import top.yukonga.miuix.kmp.icon.symbol.Help
import top.yukonga.miuix.kmp.icon.symbol.HiddenCameraDetection
import top.yukonga.miuix.kmp.icon.symbol.Hide
import top.yukonga.miuix.kmp.icon.symbol.HideSpeakerLabel
import top.yukonga.miuix.kmp.icon.symbol.HighBatteryTemperature
import top.yukonga.miuix.kmp.icon.symbol.HighBrightness
import top.yukonga.miuix.kmp.icon.symbol.HighRisk
import top.yukonga.miuix.kmp.icon.symbol.HighRiskCall
import top.yukonga.miuix.kmp.icon.symbol.HighTemperature
import top.yukonga.miuix.kmp.icon.symbol.HighlighterPen
import top.yukonga.miuix.kmp.icon.symbol.HoldCall
import top.yukonga.miuix.kmp.icon.symbol.HomeButton
import top.yukonga.miuix.kmp.icon.symbol.HomeScreen
import top.yukonga.miuix.kmp.icon.symbol.HorizontalSplit
import top.yukonga.miuix.kmp.icon.symbol.Hotspot
import top.yukonga.miuix.kmp.icon.symbol.HotspotNetwork
import top.yukonga.miuix.kmp.icon.symbol.HtmlViewer
import top.yukonga.miuix.kmp.icon.symbol.HybridPasswordWithFrame
import top.yukonga.miuix.kmp.icon.symbol.IcMultiSplitScreen
import top.yukonga.miuix.kmp.icon.symbol.IcReference
import top.yukonga.miuix.kmp.icon.symbol.IcSmallWindow
import top.yukonga.miuix.kmp.icon.symbol.IcSmallWindowLandscape
import top.yukonga.miuix.kmp.icon.symbol.IcSplitScreenHorizontal
import top.yukonga.miuix.kmp.icon.symbol.IcSplitScreenVertical
import top.yukonga.miuix.kmp.icon.symbol.IcVerticalDomainNavigation
import top.yukonga.miuix.kmp.icon.symbol.IdCard
import top.yukonga.miuix.kmp.icon.symbol.Image
import top.yukonga.miuix.kmp.icon.symbol.ImagePrinting
import top.yukonga.miuix.kmp.icon.symbol.Import
import top.yukonga.miuix.kmp.icon.symbol.IncreaseIndent
import top.yukonga.miuix.kmp.icon.symbol.IndoorSports
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.InfoFill
import top.yukonga.miuix.kmp.icon.symbol.InsertShape
import top.yukonga.miuix.kmp.icon.symbol.InsertText
import top.yukonga.miuix.kmp.icon.symbol.Install
import top.yukonga.miuix.kmp.icon.symbol.InstallationPackageCleanup
import top.yukonga.miuix.kmp.icon.symbol.InsufficientCloudStorageSpace
import top.yukonga.miuix.kmp.icon.symbol.InsuranceFinance
import top.yukonga.miuix.kmp.icon.symbol.IpAddress
import top.yukonga.miuix.kmp.icon.symbol.Iphone
import top.yukonga.miuix.kmp.icon.symbol.Italic
import top.yukonga.miuix.kmp.icon.symbol.Item
import top.yukonga.miuix.kmp.icon.symbol.JumpNext
import top.yukonga.miuix.kmp.icon.symbol.JumpPrevious
import top.yukonga.miuix.kmp.icon.symbol.JumpToRecording
import top.yukonga.miuix.kmp.icon.symbol.Key
import top.yukonga.miuix.kmp.icon.symbol.Keyboard
import top.yukonga.miuix.kmp.icon.symbol.KeyboardMouseSharing
import top.yukonga.miuix.kmp.icon.symbol.KeyboardStylus
import top.yukonga.miuix.kmp.icon.symbol.KidsSpace
import top.yukonga.miuix.kmp.icon.symbol.LargeFileCleanup
import top.yukonga.miuix.kmp.icon.symbol.LargeScreenZone
import top.yukonga.miuix.kmp.icon.symbol.Layers
import top.yukonga.miuix.kmp.icon.symbol.Layout
import top.yukonga.miuix.kmp.icon.symbol.Leaderboard
import top.yukonga.miuix.kmp.icon.symbol.LeftAlign
import top.yukonga.miuix.kmp.icon.symbol.LeftEarbud
import top.yukonga.miuix.kmp.icon.symbol.LeftLocation
import top.yukonga.miuix.kmp.icon.symbol.LeftSplitScreen1
import top.yukonga.miuix.kmp.icon.symbol.LeftSplitScreen2
import top.yukonga.miuix.kmp.icon.symbol.LeicaMoment
import top.yukonga.miuix.kmp.icon.symbol.LengthConversion
import top.yukonga.miuix.kmp.icon.symbol.Level
import top.yukonga.miuix.kmp.icon.symbol.LightDarkMode
import top.yukonga.miuix.kmp.icon.symbol.LightningPowerSaving
import top.yukonga.miuix.kmp.icon.symbol.Like
import top.yukonga.miuix.kmp.icon.symbol.LikeSelected
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.ListView
import top.yukonga.miuix.kmp.icon.symbol.ListenTogether
import top.yukonga.miuix.kmp.icon.symbol.LoanPromotion
import top.yukonga.miuix.kmp.icon.symbol.LocalRedraw
import top.yukonga.miuix.kmp.icon.symbol.Location
import top.yukonga.miuix.kmp.icon.symbol.LocationPositioning
import top.yukonga.miuix.kmp.icon.symbol.Lock
import top.yukonga.miuix.kmp.icon.symbol.LockScreen
import top.yukonga.miuix.kmp.icon.symbol.Log1
import top.yukonga.miuix.kmp.icon.symbol.Log2
import top.yukonga.miuix.kmp.icon.symbol.LowBrightness
import top.yukonga.miuix.kmp.icon.symbol.LunchBreak
import top.yukonga.miuix.kmp.icon.symbol.MagicClone
import top.yukonga.miuix.kmp.icon.symbol.MagicCutout
import top.yukonga.miuix.kmp.icon.symbol.MagicWand
import top.yukonga.miuix.kmp.icon.symbol.MainPrecipitationOccurring
import top.yukonga.miuix.kmp.icon.symbol.Maintenance
import top.yukonga.miuix.kmp.icon.symbol.Man
import top.yukonga.miuix.kmp.icon.symbol.MapAlbum
import top.yukonga.miuix.kmp.icon.symbol.MarineDisasters
import top.yukonga.miuix.kmp.icon.symbol.MarkAllAsRead
import top.yukonga.miuix.kmp.icon.symbol.MarkAsRead
import top.yukonga.miuix.kmp.icon.symbol.MarkAsUnread
import top.yukonga.miuix.kmp.icon.symbol.MediaMuted
import top.yukonga.miuix.kmp.icon.symbol.MediaSession
import top.yukonga.miuix.kmp.icon.symbol.MedicalIdCard
import top.yukonga.miuix.kmp.icon.symbol.MediumBrightness
import top.yukonga.miuix.kmp.icon.symbol.MeetingNoiseReduction
import top.yukonga.miuix.kmp.icon.symbol.Membership
import top.yukonga.miuix.kmp.icon.symbol.MemoryFunction
import top.yukonga.miuix.kmp.icon.symbol.Menu
import top.yukonga.miuix.kmp.icon.symbol.Merge
import top.yukonga.miuix.kmp.icon.symbol.Messages
import top.yukonga.miuix.kmp.icon.symbol.MeteorologicalDisasters
import top.yukonga.miuix.kmp.icon.symbol.MiHome
import top.yukonga.miuix.kmp.icon.symbol.MiTransfer
import top.yukonga.miuix.kmp.icon.symbol.MiVideoEditor
import top.yukonga.miuix.kmp.icon.symbol.Mic
import top.yukonga.miuix.kmp.icon.symbol.MicSlash
import top.yukonga.miuix.kmp.icon.symbol.Microphone
import top.yukonga.miuix.kmp.icon.symbol.MicrophoneMuted
import top.yukonga.miuix.kmp.icon.symbol.MiddlePrecipitationOccurring
import top.yukonga.miuix.kmp.icon.symbol.MindMap
import top.yukonga.miuix.kmp.icon.symbol.MindMapAddHorizontally
import top.yukonga.miuix.kmp.icon.symbol.MindMapAddParallel
import top.yukonga.miuix.kmp.icon.symbol.MiniDrama
import top.yukonga.miuix.kmp.icon.symbol.MiniGames
import top.yukonga.miuix.kmp.icon.symbol.MirrorWindow
import top.yukonga.miuix.kmp.icon.symbol.MobileNetwork
import top.yukonga.miuix.kmp.icon.symbol.Moments
import top.yukonga.miuix.kmp.icon.symbol.MomentsEditor
import top.yukonga.miuix.kmp.icon.symbol.Months
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.MoreCircle
import top.yukonga.miuix.kmp.icon.symbol.MoreConnections
import top.yukonga.miuix.kmp.icon.symbol.MoreContent
import top.yukonga.miuix.kmp.icon.symbol.MoreSettings
import top.yukonga.miuix.kmp.icon.symbol.MortgageCalculator
import top.yukonga.miuix.kmp.icon.symbol.MotionPhoto
import top.yukonga.miuix.kmp.icon.symbol.MotionSicknessRelief
import top.yukonga.miuix.kmp.icon.symbol.Mouse
import top.yukonga.miuix.kmp.icon.symbol.MoveFile
import top.yukonga.miuix.kmp.icon.symbol.Movie
import top.yukonga.miuix.kmp.icon.symbol.MultiScreen
import top.yukonga.miuix.kmp.icon.symbol.MultiSelect
import top.yukonga.miuix.kmp.icon.symbol.MultiSplitScreen
import top.yukonga.miuix.kmp.icon.symbol.MultipleFiles
import top.yukonga.miuix.kmp.icon.symbol.Music1
import top.yukonga.miuix.kmp.icon.symbol.Music2
import top.yukonga.miuix.kmp.icon.symbol.MusicAudio
import top.yukonga.miuix.kmp.icon.symbol.MyDevice
import top.yukonga.miuix.kmp.icon.symbol.MyFeedback
import top.yukonga.miuix.kmp.icon.symbol.MyServices
import top.yukonga.miuix.kmp.icon.symbol.NameCalculation
import top.yukonga.miuix.kmp.icon.symbol.NaturalGasSensorCategory
import top.yukonga.miuix.kmp.icon.symbol.NetworkAssistant
import top.yukonga.miuix.kmp.icon.symbol.NetworkCollaboration
import top.yukonga.miuix.kmp.icon.symbol.NetworkControl
import top.yukonga.miuix.kmp.icon.symbol.NetworkDiagnostics
import top.yukonga.miuix.kmp.icon.symbol.NewArrivals
import top.yukonga.miuix.kmp.icon.symbol.NewMessage
import top.yukonga.miuix.kmp.icon.symbol.NewPhoneNewDevice
import top.yukonga.miuix.kmp.icon.symbol.NewWindow
import top.yukonga.miuix.kmp.icon.symbol.Next
import top.yukonga.miuix.kmp.icon.symbol.NextFill
import top.yukonga.miuix.kmp.icon.symbol.NextForward
import top.yukonga.miuix.kmp.icon.symbol.NextLine
import top.yukonga.miuix.kmp.icon.symbol.NextSetCircleBottom
import top.yukonga.miuix.kmp.icon.symbol.Nfc
import top.yukonga.miuix.kmp.icon.symbol.NfcLink
import top.yukonga.miuix.kmp.icon.symbol.NoCallBlockingRecords
import top.yukonga.miuix.kmp.icon.symbol.NoCardSelected
import top.yukonga.miuix.kmp.icon.symbol.NoContent
import top.yukonga.miuix.kmp.icon.symbol.NoDrivingRestrictions
import top.yukonga.miuix.kmp.icon.symbol.NoNetwork1
import top.yukonga.miuix.kmp.icon.symbol.NoNetwork2
import top.yukonga.miuix.kmp.icon.symbol.NoOperation
import top.yukonga.miuix.kmp.icon.symbol.NoSignal
import top.yukonga.miuix.kmp.icon.symbol.NoSimCard
import top.yukonga.miuix.kmp.icon.symbol.NoSunProtectionNeeded
import top.yukonga.miuix.kmp.icon.symbol.NoiseCancellation
import top.yukonga.miuix.kmp.icon.symbol.NotInterested
import top.yukonga.miuix.kmp.icon.symbol.NotSuitableForCarWash
import top.yukonga.miuix.kmp.icon.symbol.NotSusceptibleToCold
import top.yukonga.miuix.kmp.icon.symbol.Notepad
import top.yukonga.miuix.kmp.icon.symbol.Notes
import top.yukonga.miuix.kmp.icon.symbol.NotesFill
import top.yukonga.miuix.kmp.icon.symbol.NotificationMuted
import top.yukonga.miuix.kmp.icon.symbol.NotificationReminders
import top.yukonga.miuix.kmp.icon.symbol.Notifications
import top.yukonga.miuix.kmp.icon.symbol.NotificationsStatusBar
import top.yukonga.miuix.kmp.icon.symbol.NumeralSystemConversion
import top.yukonga.miuix.kmp.icon.symbol.NumericPassword
import top.yukonga.miuix.kmp.icon.symbol.NumericPasswordWithFrame
import top.yukonga.miuix.kmp.icon.symbol.OddNumberLicensePlateRestriction
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.OnThisDay
import top.yukonga.miuix.kmp.icon.symbol.Online
import top.yukonga.miuix.kmp.icon.symbol.OpenWithOtherApp
import top.yukonga.miuix.kmp.icon.symbol.OptimizationBoost
import top.yukonga.miuix.kmp.icon.symbol.OrderedList
import top.yukonga.miuix.kmp.icon.symbol.OrientationLock
import top.yukonga.miuix.kmp.icon.symbol.OrientationLockOff
import top.yukonga.miuix.kmp.icon.symbol.OutdoorSports
import top.yukonga.miuix.kmp.icon.symbol.OuterScreenApps
import top.yukonga.miuix.kmp.icon.symbol.OverseasMusic
import top.yukonga.miuix.kmp.icon.symbol.Overview
import top.yukonga.miuix.kmp.icon.symbol.PadDevice
import top.yukonga.miuix.kmp.icon.symbol.PadMyDevice
import top.yukonga.miuix.kmp.icon.symbol.Page
import top.yukonga.miuix.kmp.icon.symbol.PageDown
import top.yukonga.miuix.kmp.icon.symbol.PageUp
import top.yukonga.miuix.kmp.icon.symbol.Panorama
import top.yukonga.miuix.kmp.icon.symbol.PaperTexture
import top.yukonga.miuix.kmp.icon.symbol.Paste
import top.yukonga.miuix.kmp.icon.symbol.PasteEditPoint
import top.yukonga.miuix.kmp.icon.symbol.Pause
import top.yukonga.miuix.kmp.icon.symbol.PauseFill
import top.yukonga.miuix.kmp.icon.symbol.PauseWithCircle
import top.yukonga.miuix.kmp.icon.symbol.PauseWithCircleBottom
import top.yukonga.miuix.kmp.icon.symbol.PenPouch
import top.yukonga.miuix.kmp.icon.symbol.Percentage
import top.yukonga.miuix.kmp.icon.symbol.PersonalIncomeTaxCalculator
import top.yukonga.miuix.kmp.icon.symbol.Pet
import top.yukonga.miuix.kmp.icon.symbol.Phone
import top.yukonga.miuix.kmp.icon.symbol.PhoneBackupRestore
import top.yukonga.miuix.kmp.icon.symbol.PhoneIcon
import top.yukonga.miuix.kmp.icon.symbol.PhoneLayout
import top.yukonga.miuix.kmp.icon.symbol.PhoneSeismometer
import top.yukonga.miuix.kmp.icon.symbol.Photos
import top.yukonga.miuix.kmp.icon.symbol.Pin
import top.yukonga.miuix.kmp.icon.symbol.PixelCleanup
import top.yukonga.miuix.kmp.icon.symbol.Play
import top.yukonga.miuix.kmp.icon.symbol.PlayFill
import top.yukonga.miuix.kmp.icon.symbol.PlaybackSpeed
import top.yukonga.miuix.kmp.icon.symbol.Playlist
import top.yukonga.miuix.kmp.icon.symbol.Portal
import top.yukonga.miuix.kmp.icon.symbol.Portrait
import top.yukonga.miuix.kmp.icon.symbol.Power
import top.yukonga.miuix.kmp.icon.symbol.PowerSavingBattery
import top.yukonga.miuix.kmp.icon.symbol.Ppt
import top.yukonga.miuix.kmp.icon.symbol.PptNotes
import top.yukonga.miuix.kmp.icon.symbol.PresentPersonalMedicalIdCard
import top.yukonga.miuix.kmp.icon.symbol.PreviousFill
import top.yukonga.miuix.kmp.icon.symbol.PreviousLine
import top.yukonga.miuix.kmp.icon.symbol.Print
import top.yukonga.miuix.kmp.icon.symbol.Printer
import top.yukonga.miuix.kmp.icon.symbol.Privacy
import top.yukonga.miuix.kmp.icon.symbol.PrivacyLab
import top.yukonga.miuix.kmp.icon.symbol.PrivacyProtectionWatermark
import top.yukonga.miuix.kmp.icon.symbol.PrivacySecurity
import top.yukonga.miuix.kmp.icon.symbol.Processor
import top.yukonga.miuix.kmp.icon.symbol.Professional
import top.yukonga.miuix.kmp.icon.symbol.Profile
import top.yukonga.miuix.kmp.icon.symbol.Prohibit
import top.yukonga.miuix.kmp.icon.symbol.ProhibitFill
import top.yukonga.miuix.kmp.icon.symbol.Promotions
import top.yukonga.miuix.kmp.icon.symbol.QQ
import top.yukonga.miuix.kmp.icon.symbol.QrCode
import top.yukonga.miuix.kmp.icon.symbol.QuickNotes
import top.yukonga.miuix.kmp.icon.symbol.QuietMode
import top.yukonga.miuix.kmp.icon.symbol.QuotationMarks
import top.yukonga.miuix.kmp.icon.symbol.Rainstorm
import top.yukonga.miuix.kmp.icon.symbol.Ram
import top.yukonga.miuix.kmp.icon.symbol.Raw
import top.yukonga.miuix.kmp.icon.symbol.Read
import top.yukonga.miuix.kmp.icon.symbol.RealEstateAgency
import top.yukonga.miuix.kmp.icon.symbol.RearScreen
import top.yukonga.miuix.kmp.icon.symbol.Recent
import top.yukonga.miuix.kmp.icon.symbol.RecentTasks
import top.yukonga.miuix.kmp.icon.symbol.Recording
import top.yukonga.miuix.kmp.icon.symbol.RecordingFill
import top.yukonga.miuix.kmp.icon.symbol.RecordingTape
import top.yukonga.miuix.kmp.icon.symbol.RedPacketAssistant
import top.yukonga.miuix.kmp.icon.symbol.Redo
import top.yukonga.miuix.kmp.icon.symbol.ReferenceFace
import top.yukonga.miuix.kmp.icon.symbol.ReferencePose
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.Remove1
import top.yukonga.miuix.kmp.icon.symbol.Remove2
import top.yukonga.miuix.kmp.icon.symbol.RemoveContact
import top.yukonga.miuix.kmp.icon.symbol.Rename
import top.yukonga.miuix.kmp.icon.symbol.Repair1
import top.yukonga.miuix.kmp.icon.symbol.Repair2
import top.yukonga.miuix.kmp.icon.symbol.RepairMode
import top.yukonga.miuix.kmp.icon.symbol.RepairPricing
import top.yukonga.miuix.kmp.icon.symbol.Replace
import top.yukonga.miuix.kmp.icon.symbol.Reply
import top.yukonga.miuix.kmp.icon.symbol.ReplyAll
import top.yukonga.miuix.kmp.icon.symbol.Report
import top.yukonga.miuix.kmp.icon.symbol.ReportEarthquakeInfo
import top.yukonga.miuix.kmp.icon.symbol.Reset
import top.yukonga.miuix.kmp.icon.symbol.ResetFill
import top.yukonga.miuix.kmp.icon.symbol.Resolution
import top.yukonga.miuix.kmp.icon.symbol.Restricted0
import top.yukonga.miuix.kmp.icon.symbol.Restricted1
import top.yukonga.miuix.kmp.icon.symbol.Restricted16
import top.yukonga.miuix.kmp.icon.symbol.Restricted2
import top.yukonga.miuix.kmp.icon.symbol.Restricted27
import top.yukonga.miuix.kmp.icon.symbol.Restricted3
import top.yukonga.miuix.kmp.icon.symbol.Restricted38
import top.yukonga.miuix.kmp.icon.symbol.Restricted4
import top.yukonga.miuix.kmp.icon.symbol.Restricted49
import top.yukonga.miuix.kmp.icon.symbol.Restricted5
import top.yukonga.miuix.kmp.icon.symbol.Restricted50
import top.yukonga.miuix.kmp.icon.symbol.Restricted6
import top.yukonga.miuix.kmp.icon.symbol.Restricted7
import top.yukonga.miuix.kmp.icon.symbol.Restricted8
import top.yukonga.miuix.kmp.icon.symbol.Restricted9
import top.yukonga.miuix.kmp.icon.symbol.ReverseCharging
import top.yukonga.miuix.kmp.icon.symbol.Rewind
import top.yukonga.miuix.kmp.icon.symbol.RightAlign
import top.yukonga.miuix.kmp.icon.symbol.RightEarbud
import top.yukonga.miuix.kmp.icon.symbol.RightSplitScreen1
import top.yukonga.miuix.kmp.icon.symbol.RightSplitScreen2
import top.yukonga.miuix.kmp.icon.symbol.RingtoneMuted
import top.yukonga.miuix.kmp.icon.symbol.RiskComplaint
import top.yukonga.miuix.kmp.icon.symbol.RoadIcing
import top.yukonga.miuix.kmp.icon.symbol.Roaming
import top.yukonga.miuix.kmp.icon.symbol.Rocket
import top.yukonga.miuix.kmp.icon.symbol.RotateLeft
import top.yukonga.miuix.kmp.icon.symbol.Router
import top.yukonga.miuix.kmp.icon.symbol.SU7UltraTrack
import top.yukonga.miuix.kmp.icon.symbol.SafeSharing
import top.yukonga.miuix.kmp.icon.symbol.Sandstorm
import top.yukonga.miuix.kmp.icon.symbol.Satellite
import top.yukonga.miuix.kmp.icon.symbol.SatelliteNetwork
import top.yukonga.miuix.kmp.icon.symbol.Save
import top.yukonga.miuix.kmp.icon.symbol.Scan
import top.yukonga.miuix.kmp.icon.symbol.Schedule
import top.yukonga.miuix.kmp.icon.symbol.ScheduleManagement
import top.yukonga.miuix.kmp.icon.symbol.ScheduledPowerOnOff
import top.yukonga.miuix.kmp.icon.symbol.ScreenCapture
import top.yukonga.miuix.kmp.icon.symbol.ScreenCaptureRecording
import top.yukonga.miuix.kmp.icon.symbol.ScreenCasting
import top.yukonga.miuix.kmp.icon.symbol.ScreenFlickering
import top.yukonga.miuix.kmp.icon.symbol.ScreenMirroring
import top.yukonga.miuix.kmp.icon.symbol.ScreenProtectionActive
import top.yukonga.miuix.kmp.icon.symbol.ScreenRecognition
import top.yukonga.miuix.kmp.icon.symbol.ScreenRecording
import top.yukonga.miuix.kmp.icon.symbol.ScreenSharingProtection
import top.yukonga.miuix.kmp.icon.symbol.ScreenSize
import top.yukonga.miuix.kmp.icon.symbol.ScreenshotScreenRecording
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.SearchBoxClear
import top.yukonga.miuix.kmp.icon.symbol.SearchDevice
import top.yukonga.miuix.kmp.icon.symbol.SearchEnhancement
import top.yukonga.miuix.kmp.icon.symbol.Security1
import top.yukonga.miuix.kmp.icon.symbol.Security2
import top.yukonga.miuix.kmp.icon.symbol.SecurityEmergency
import top.yukonga.miuix.kmp.icon.symbol.SecurityStatus
import top.yukonga.miuix.kmp.icon.symbol.SelectAll
import top.yukonga.miuix.kmp.icon.symbol.Selfie
import top.yukonga.miuix.kmp.icon.symbol.Send
import top.yukonga.miuix.kmp.icon.symbol.SendActivation
import top.yukonga.miuix.kmp.icon.symbol.Sensor
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.icon.symbol.SharedAlbum
import top.yukonga.miuix.kmp.icon.symbol.SharedMembers
import top.yukonga.miuix.kmp.icon.symbol.ShortVideo
import top.yukonga.miuix.kmp.icon.symbol.Show
import top.yukonga.miuix.kmp.icon.symbol.ShowSpeakerLabel
import top.yukonga.miuix.kmp.icon.symbol.ShutdownPasswordVerification
import top.yukonga.miuix.kmp.icon.symbol.Sidebar
import top.yukonga.miuix.kmp.icon.symbol.SidebarCollapse
import top.yukonga.miuix.kmp.icon.symbol.SidebarExpand
import top.yukonga.miuix.kmp.icon.symbol.Signal
import top.yukonga.miuix.kmp.icon.symbol.SignalStrength
import top.yukonga.miuix.kmp.icon.symbol.SimCardSecurityProtection
import top.yukonga.miuix.kmp.icon.symbol.SimilarFilter
import top.yukonga.miuix.kmp.icon.symbol.Sleep
import top.yukonga.miuix.kmp.icon.symbol.Slideshow
import top.yukonga.miuix.kmp.icon.symbol.SlowMotion
import top.yukonga.miuix.kmp.icon.symbol.SmallPrecipitationOccurring
import top.yukonga.miuix.kmp.icon.symbol.SmallWindow
import top.yukonga.miuix.kmp.icon.symbol.SmallWindowFold
import top.yukonga.miuix.kmp.icon.symbol.SmallWindowPhone
import top.yukonga.miuix.kmp.icon.symbol.SmartAgent
import top.yukonga.miuix.kmp.icon.symbol.SmartLockCategory
import top.yukonga.miuix.kmp.icon.symbol.SmartMovie
import top.yukonga.miuix.kmp.icon.symbol.SmartSpeakerWithScreen
import top.yukonga.miuix.kmp.icon.symbol.Smile
import top.yukonga.miuix.kmp.icon.symbol.Smog
import top.yukonga.miuix.kmp.icon.symbol.SmokeSensorCategory
import top.yukonga.miuix.kmp.icon.symbol.SnowSnowing
import top.yukonga.miuix.kmp.icon.symbol.Sort1
import top.yukonga.miuix.kmp.icon.symbol.Sort2
import top.yukonga.miuix.kmp.icon.symbol.Sos
import top.yukonga.miuix.kmp.icon.symbol.Sound
import top.yukonga.miuix.kmp.icon.symbol.SoundVibration
import top.yukonga.miuix.kmp.icon.symbol.SoundWave
import top.yukonga.miuix.kmp.icon.symbol.Spam
import top.yukonga.miuix.kmp.icon.symbol.Speaker
import top.yukonga.miuix.kmp.icon.symbol.SpeedConversion
import top.yukonga.miuix.kmp.icon.symbol.SpeedPlayback0Point5x
import top.yukonga.miuix.kmp.icon.symbol.SpeedPlayback1x
import top.yukonga.miuix.kmp.icon.symbol.Sports
import top.yukonga.miuix.kmp.icon.symbol.StandardCharging
import top.yukonga.miuix.kmp.icon.symbol.Starred
import top.yukonga.miuix.kmp.icon.symbol.Start
import top.yukonga.miuix.kmp.icon.symbol.StartFill
import top.yukonga.miuix.kmp.icon.symbol.Steps
import top.yukonga.miuix.kmp.icon.symbol.StereoSpeaker
import top.yukonga.miuix.kmp.icon.symbol.Sticker
import top.yukonga.miuix.kmp.icon.symbol.Stitching
import top.yukonga.miuix.kmp.icon.symbol.Stop
import top.yukonga.miuix.kmp.icon.symbol.Stopwatch
import top.yukonga.miuix.kmp.icon.symbol.Store
import top.yukonga.miuix.kmp.icon.symbol.Strikethrough
import top.yukonga.miuix.kmp.icon.symbol.Structure
import top.yukonga.miuix.kmp.icon.symbol.Stylus
import top.yukonga.miuix.kmp.icon.symbol.SubnetMask
import top.yukonga.miuix.kmp.icon.symbol.SubtitleTranscription
import top.yukonga.miuix.kmp.icon.symbol.Subtract
import top.yukonga.miuix.kmp.icon.symbol.SubtractSetCircleBottom
import top.yukonga.miuix.kmp.icon.symbol.SuitableForCarWash
import top.yukonga.miuix.kmp.icon.symbol.SuitableForHeavyJacket
import top.yukonga.miuix.kmp.icon.symbol.SuitableForLightJacket
import top.yukonga.miuix.kmp.icon.symbol.SuitableForLongSleeves
import top.yukonga.miuix.kmp.icon.symbol.SuitableForShortSleeves
import top.yukonga.miuix.kmp.icon.symbol.SuitableForWindbreaker
import top.yukonga.miuix.kmp.icon.symbol.SunProtectionAdvised
import top.yukonga.miuix.kmp.icon.symbol.SuperXiaoai
import top.yukonga.miuix.kmp.icon.symbol.SuperXiaoaiMuted
import top.yukonga.miuix.kmp.icon.symbol.Surround
import top.yukonga.miuix.kmp.icon.symbol.SwapSmallWindows
import top.yukonga.miuix.kmp.icon.symbol.Switch
import top.yukonga.miuix.kmp.icon.symbol.SwitchBackground
import top.yukonga.miuix.kmp.icon.symbol.SwitchCamera
import top.yukonga.miuix.kmp.icon.symbol.SystemClone
import top.yukonga.miuix.kmp.icon.symbol.SystemPersonalization
import top.yukonga.miuix.kmp.icon.symbol.SystemUpdate
import top.yukonga.miuix.kmp.icon.symbol.Tags
import top.yukonga.miuix.kmp.icon.symbol.TakePhoto
import top.yukonga.miuix.kmp.icon.symbol.Talkback
import top.yukonga.miuix.kmp.icon.symbol.TaskManager
import top.yukonga.miuix.kmp.icon.symbol.Tasks
import top.yukonga.miuix.kmp.icon.symbol.Taxi
import top.yukonga.miuix.kmp.icon.symbol.TelecomFraudProtection
import top.yukonga.miuix.kmp.icon.symbol.TemperatureConversion
import top.yukonga.miuix.kmp.icon.symbol.TextExtraction
import top.yukonga.miuix.kmp.icon.symbol.TextInput
import top.yukonga.miuix.kmp.icon.symbol.Th1
import top.yukonga.miuix.kmp.icon.symbol.Th10
import top.yukonga.miuix.kmp.icon.symbol.Th11
import top.yukonga.miuix.kmp.icon.symbol.Th12
import top.yukonga.miuix.kmp.icon.symbol.Th13
import top.yukonga.miuix.kmp.icon.symbol.Th14
import top.yukonga.miuix.kmp.icon.symbol.Th15
import top.yukonga.miuix.kmp.icon.symbol.Th16
import top.yukonga.miuix.kmp.icon.symbol.Th17
import top.yukonga.miuix.kmp.icon.symbol.Th18
import top.yukonga.miuix.kmp.icon.symbol.Th19
import top.yukonga.miuix.kmp.icon.symbol.Th2
import top.yukonga.miuix.kmp.icon.symbol.Th20
import top.yukonga.miuix.kmp.icon.symbol.Th21
import top.yukonga.miuix.kmp.icon.symbol.Th22
import top.yukonga.miuix.kmp.icon.symbol.Th23
import top.yukonga.miuix.kmp.icon.symbol.Th24
import top.yukonga.miuix.kmp.icon.symbol.Th25
import top.yukonga.miuix.kmp.icon.symbol.Th26
import top.yukonga.miuix.kmp.icon.symbol.Th27
import top.yukonga.miuix.kmp.icon.symbol.Th28
import top.yukonga.miuix.kmp.icon.symbol.Th29
import top.yukonga.miuix.kmp.icon.symbol.Th3
import top.yukonga.miuix.kmp.icon.symbol.Th30
import top.yukonga.miuix.kmp.icon.symbol.Th31
import top.yukonga.miuix.kmp.icon.symbol.Th4
import top.yukonga.miuix.kmp.icon.symbol.Th5
import top.yukonga.miuix.kmp.icon.symbol.Th6
import top.yukonga.miuix.kmp.icon.symbol.Th7
import top.yukonga.miuix.kmp.icon.symbol.Th8
import top.yukonga.miuix.kmp.icon.symbol.Th9
import top.yukonga.miuix.kmp.icon.symbol.Theme
import top.yukonga.miuix.kmp.icon.symbol.ThemeCategories
import top.yukonga.miuix.kmp.icon.symbol.ThirdPartyAppsData
import top.yukonga.miuix.kmp.icon.symbol.Thumbnail
import top.yukonga.miuix.kmp.icon.symbol.ThunderAndLightning
import top.yukonga.miuix.kmp.icon.symbol.TimeLapse
import top.yukonga.miuix.kmp.icon.symbol.Timer
import top.yukonga.miuix.kmp.icon.symbol.ToDo
import top.yukonga.miuix.kmp.icon.symbol.ToggleControlShortcut
import top.yukonga.miuix.kmp.icon.symbol.Toolbox
import top.yukonga.miuix.kmp.icon.symbol.TopDownloads
import top.yukonga.miuix.kmp.icon.symbol.TopNavigation
import top.yukonga.miuix.kmp.icon.symbol.TopSplitScreen1
import top.yukonga.miuix.kmp.icon.symbol.TopSplitScreen2
import top.yukonga.miuix.kmp.icon.symbol.TouchHaptics
import top.yukonga.miuix.kmp.icon.symbol.Translate
import top.yukonga.miuix.kmp.icon.symbol.TransparencyMode
import top.yukonga.miuix.kmp.icon.symbol.Trim
import top.yukonga.miuix.kmp.icon.symbol.Tty
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.icon.symbol.Tv
import top.yukonga.miuix.kmp.icon.symbol.TvSoundbar
import top.yukonga.miuix.kmp.icon.symbol.TvStereo
import top.yukonga.miuix.kmp.icon.symbol.Typhoon
import top.yukonga.miuix.kmp.icon.symbol.UmbrellaNeeded
import top.yukonga.miuix.kmp.icon.symbol.UmbrellaNotNeeded
import top.yukonga.miuix.kmp.icon.symbol.Underline
import top.yukonga.miuix.kmp.icon.symbol.Undo
import top.yukonga.miuix.kmp.icon.symbol.Universal
import top.yukonga.miuix.kmp.icon.symbol.UniversalRemote
import top.yukonga.miuix.kmp.icon.symbol.Unlock
import top.yukonga.miuix.kmp.icon.symbol.UnorderedList
import top.yukonga.miuix.kmp.icon.symbol.Unpin
import top.yukonga.miuix.kmp.icon.symbol.Unstar
import top.yukonga.miuix.kmp.icon.symbol.Up
import top.yukonga.miuix.kmp.icon.symbol.Update
import top.yukonga.miuix.kmp.icon.symbol.UploadCloud
import top.yukonga.miuix.kmp.icon.symbol.UppercaseNumerals
import top.yukonga.miuix.kmp.icon.symbol.UsageExperienceEvaluation
import top.yukonga.miuix.kmp.icon.symbol.UsageHelp
import top.yukonga.miuix.kmp.icon.symbol.Usb
import top.yukonga.miuix.kmp.icon.symbol.UsbDrive
import top.yukonga.miuix.kmp.icon.symbol.UsbDriveBackupRestore
import top.yukonga.miuix.kmp.icon.symbol.VerticalSplit
import top.yukonga.miuix.kmp.icon.symbol.VerySusceptibleToCold
import top.yukonga.miuix.kmp.icon.symbol.Vibration
import top.yukonga.miuix.kmp.icon.symbol.VibrationOff
import top.yukonga.miuix.kmp.icon.symbol.Video
import top.yukonga.miuix.kmp.icon.symbol.VideoEffects
import top.yukonga.miuix.kmp.icon.symbol.VideoSpecialCleanup
import top.yukonga.miuix.kmp.icon.symbol.Videography
import top.yukonga.miuix.kmp.icon.symbol.View
import top.yukonga.miuix.kmp.icon.symbol.ViewInDocumentViewer
import top.yukonga.miuix.kmp.icon.symbol.ViewWatchOnWrist
import top.yukonga.miuix.kmp.icon.symbol.VirusScan
import top.yukonga.miuix.kmp.icon.symbol.Vlog
import top.yukonga.miuix.kmp.icon.symbol.VoWifi
import top.yukonga.miuix.kmp.icon.symbol.VoWifi1
import top.yukonga.miuix.kmp.icon.symbol.VoWifi2
import top.yukonga.miuix.kmp.icon.symbol.Volte
import top.yukonga.miuix.kmp.icon.symbol.VolteNoService
import top.yukonga.miuix.kmp.icon.symbol.VolumeConversion
import top.yukonga.miuix.kmp.icon.symbol.VolumeHigh
import top.yukonga.miuix.kmp.icon.symbol.VolumeLow
import top.yukonga.miuix.kmp.icon.symbol.VolumeOff
import top.yukonga.miuix.kmp.icon.symbol.VolumeUp
import top.yukonga.miuix.kmp.icon.symbol.Vpn
import top.yukonga.miuix.kmp.icon.symbol.Vr
import top.yukonga.miuix.kmp.icon.symbol.Waiting
import top.yukonga.miuix.kmp.icon.symbol.Wallet
import top.yukonga.miuix.kmp.icon.symbol.Wallpaper
import top.yukonga.miuix.kmp.icon.symbol.WatchingVideo
import top.yukonga.miuix.kmp.icon.symbol.WaterLeakSensorCategory
import top.yukonga.miuix.kmp.icon.symbol.WearableUniversal
import top.yukonga.miuix.kmp.icon.symbol.WebProtection
import top.yukonga.miuix.kmp.icon.symbol.Webcam
import top.yukonga.miuix.kmp.icon.symbol.Weeks
import top.yukonga.miuix.kmp.icon.symbol.WeightConversion
import top.yukonga.miuix.kmp.icon.symbol.Whatsapp
import top.yukonga.miuix.kmp.icon.symbol.WholeHouseAudio
import top.yukonga.miuix.kmp.icon.symbol.WiFiAnomaly
import top.yukonga.miuix.kmp.icon.symbol.Widget
import top.yukonga.miuix.kmp.icon.symbol.Wifi63Bars
import top.yukonga.miuix.kmp.icon.symbol.Wifi73Bars
import top.yukonga.miuix.kmp.icon.symbol.WiredEarphones
import top.yukonga.miuix.kmp.icon.symbol.WiredHdmi
import top.yukonga.miuix.kmp.icon.symbol.Wlan
import top.yukonga.miuix.kmp.icon.symbol.WlanTechnicalStandard
import top.yukonga.miuix.kmp.icon.symbol.Woman
import top.yukonga.miuix.kmp.icon.symbol.WorldClock
import top.yukonga.miuix.kmp.icon.symbol.Xiaoai
import top.yukonga.miuix.kmp.icon.symbol.XiaoaiMemory
import top.yukonga.miuix.kmp.icon.symbol.Xiaomi
import top.yukonga.miuix.kmp.icon.symbol.XiaomiCard
import top.yukonga.miuix.kmp.icon.symbol.XiaomiCommunity
import top.yukonga.miuix.kmp.icon.symbol.XiaomiListen
import top.yukonga.miuix.kmp.icon.symbol.XiaomiOneFingerLink
import top.yukonga.miuix.kmp.icon.symbol.XiaomiSmartBand
import top.yukonga.miuix.kmp.icon.symbol.XiaomiWatchRound
import top.yukonga.miuix.kmp.icon.symbol.XiaomiWatchSquare
import top.yukonga.miuix.kmp.icon.symbol.Years
import top.yukonga.miuix.kmp.icon.symbol.ZoomInFullScreen
import top.yukonga.miuix.kmp.icon.symbol.ZoomOut
import top.yukonga.miuix.kmp.icon.symbol.ZoomOutWindow
import top.yukonga.miuix.kmp.icon.symbol.ZoomRing
import top.yukonga.miuix.kmp.symbol.VariableSymbol

internal data class MiuixIconEntry(
    val id: String,
    val label: String,
    val keywords: String,
    val symbol: VariableSymbol,
    val searchBlob: String = "$id $label $keywords".lowercase(),
)

/** All miuix-icons-symbol 0.9.5-rc07 declarations, with frequently used icons first. */
internal object MiuixIconsCatalog {
    const val TOTAL_COUNT = 920

    // Keep the static symbol references in separate methods, below the JVM method size limit.
    private val catalog = lazy {
        buildList<MiuixIconEntry>(TOTAL_COUNT) {
            addFeatured()
            addAToB()
            addCToE()
            addFToL()
            addMToP()
            addQToR()
            addS()
            addTToZ()
        }
    }

    val entries: List<MiuixIconEntry> by catalog

    fun peekCached(): List<MiuixIconEntry>? = if (catalog.isInitialized()) entries else null

    suspend fun load(): List<MiuixIconEntry> =
        peekCached() ?: withContext(Dispatchers.Default) { entries }

    private fun MutableList<MiuixIconEntry>.icon(symbol: VariableSymbol, label: String, keywords: String) {
        add(MiuixIconEntry(symbol.name, label, keywords, symbol))
    }

    private fun MutableList<MiuixIconEntry>.addFeatured() {
        icon(MiuixIcons.Symbol.Search, "搜索", "查找")
        icon(MiuixIcons.Symbol.Settings, "设置", "系统设置 偏好")
        icon(MiuixIcons.Symbol.HomeScreen, "桌面", "Home Screen 主页 屏幕 截屏")
        icon(MiuixIcons.Symbol.HomeButton, "主页", "Home Button 桌面")
        icon(MiuixIcons.Symbol.Scan, "扫一扫", "扫描 扫码")
        icon(MiuixIcons.Symbol.AiScan, "AI 识屏", "Ai Scan 智能 ai 扫描 扫码")
        icon(MiuixIcons.Symbol.Ai, "AI", "智能 ai")
        icon(MiuixIcons.Symbol.SuperXiaoai, "超级小爱", "Super Xiaoai")
        icon(MiuixIcons.Symbol.Translate, "翻译", "翻译工具 语言")
        icon(MiuixIcons.Symbol.Calculator, "计算器", "计算 算术")
        icon(MiuixIcons.Symbol.Camera1, "相机", "Camera 1 拍照")
        icon(MiuixIcons.Symbol.Camera2, "拍照", "Camera 2 相机")
        icon(MiuixIcons.Symbol.Photos, "相册", "照片 图库")
        icon(MiuixIcons.Symbol.Image, "图片", "图像 照片")
        icon(MiuixIcons.Symbol.Video, "视频", "播放 影片")
        icon(MiuixIcons.Symbol.Music1, "音乐", "Music 1")
        icon(MiuixIcons.Symbol.Music2, "音频", "Music 2 音乐")
        icon(MiuixIcons.Symbol.Wlan, "Wi-Fi", "wifi 无线 网络")
        icon(MiuixIcons.Symbol.Wifi63Bars, "Wi-Fi 6", "Wifi 63 Bars wifi 无线 网络")
        icon(MiuixIcons.Symbol.Wifi73Bars, "Wi-Fi 7", "Wifi 73 Bars wifi 无线 网络")
        icon(MiuixIcons.Symbol.Bluetooth, "蓝牙", "无线连接 配对")
        icon(MiuixIcons.Symbol.Hotspot, "热点", "个人热点 网络共享")
        icon(MiuixIcons.Symbol.MobileNetwork, "移动网络", "Mobile Network 网络")
        icon(MiuixIcons.Symbol.GlobalVpn, "VPN", "Global Vpn 代理 vpn")
        icon(MiuixIcons.Symbol.Flashlight, "手电筒", "照明 闪光灯")
        icon(MiuixIcons.Symbol.DisplayBrightness, "亮度", "Display Brightness 显示 屏幕")
        icon(MiuixIcons.Symbol.EyeProtection, "护眼", "Eye Protection 眼睛")
        icon(MiuixIcons.Symbol.Battery, "电池", "电量")
        icon(MiuixIcons.Symbol.BatteryPowerSavingMode, "省电", "Battery Power Saving Mode 电池 电量 电源")
        icon(MiuixIcons.Symbol.Power, "电源", "电源键 关机")
        icon(MiuixIcons.Symbol.BeastMode, "性能模式", "Beast Mode")
        icon(MiuixIcons.Symbol.Lock, "锁定", "加密")
        icon(MiuixIcons.Symbol.Unlock, "解锁", "开锁")
        icon(MiuixIcons.Symbol.LockScreen, "锁屏", "Lock Screen 锁定 加密 屏幕 截屏")
        icon(MiuixIcons.Symbol.Key, "钥匙", "密码")
        icon(MiuixIcons.Symbol.Privacy, "隐私", "隐私保护 眼睛")
        icon(MiuixIcons.Symbol.Security1, "安全", "Security 1")
        icon(MiuixIcons.Symbol.Security2, "防护", "Security 2 安全")
        icon(MiuixIcons.Symbol.Fingerprint, "指纹密码", "指纹识别 指纹解锁 生物识别 Fingerprint Face Password")
        icon(MiuixIcons.Symbol.ScreenCapture, "截屏", "Screen Capture 屏幕")
        icon(MiuixIcons.Symbol.ScreenRecording, "录屏", "Screen Recording 屏幕 截屏 录音")
        icon(MiuixIcons.Symbol.ScreenCasting, "投屏", "Screen Casting 屏幕 截屏")
        icon(MiuixIcons.Symbol.ScreenMirroring, "镜像投屏", "Screen Mirroring 屏幕 截屏")
        icon(MiuixIcons.Symbol.SmallWindow, "小窗", "Small Window 窗口")
        icon(MiuixIcons.Symbol.RecentTasks, "最近任务", "Recent Tasks 待办")
        icon(MiuixIcons.Symbol.MultiSplitScreen, "多分屏", "Multi Split Screen 分屏 屏幕 截屏")
        icon(MiuixIcons.Symbol.ControlCenter, "控制中心", "Control Center 控制")
        icon(MiuixIcons.Symbol.Share, "分享", "共享 发送")
        icon(MiuixIcons.Symbol.Copy, "复制", "拷贝 剪贴板")
        icon(MiuixIcons.Symbol.Paste, "粘贴", "粘贴板 剪贴板")
        icon(MiuixIcons.Symbol.Cut, "剪切", "剪刀 裁剪")
        icon(MiuixIcons.Symbol.Link, "链接", "网址 链接地址")
        icon(MiuixIcons.Symbol.Bookmark, "书签", "收藏夹 标记")
        icon(MiuixIcons.Symbol.Starred, "收藏", "星标 星星")
        icon(MiuixIcons.Symbol.Favorites, "喜爱", "喜欢 爱心 收藏")
        icon(MiuixIcons.Symbol.Pin, "置顶", "固定 图钉")
        icon(MiuixIcons.Symbol.Download, "下载", "下载文件 保存")
        icon(MiuixIcons.Symbol.UploadCloud, "云上传", "Upload Cloud 上传 云 云盘")
        icon(MiuixIcons.Symbol.CloudFill, "云端", "Cloud Fill 云 云盘")
        icon(MiuixIcons.Symbol.Backup, "备份", "备份数据 还原")
        icon(MiuixIcons.Symbol.Folder, "文件夹", "目录 文件管理")
        icon(MiuixIcons.Symbol.File, "文件", "文档 纸张")
        icon(MiuixIcons.Symbol.Document, "文档", "文本 文件")
        icon(MiuixIcons.Symbol.Notes, "笔记", "便签 记事本")
        icon(MiuixIcons.Symbol.QuickNotes, "速记", "Quick Notes 笔记")
        icon(MiuixIcons.Symbol.Edit, "编辑", "修改 铅笔")
        icon(MiuixIcons.Symbol.Delete, "删除", "移除 垃圾桶")
        icon(MiuixIcons.Symbol.Clear, "清理", "清除 橡皮擦")
        icon(MiuixIcons.Symbol.Refresh, "刷新", "重新加载 刷新页面")
        icon(MiuixIcons.Symbol.Reset, "重置", "还原 恢复")
        icon(MiuixIcons.Symbol.Phone, "电话", "手机")
        icon(MiuixIcons.Symbol.Dialer, "拨号", "拨号盘 电话")
        icon(MiuixIcons.Symbol.Messages, "短信", "消息")
        icon(MiuixIcons.Symbol.Email, "邮件", "邮箱 信封")
        icon(MiuixIcons.Symbol.Contacts, "联系人", "通讯录 用户")
        icon(MiuixIcons.Symbol.Location, "定位", "位置 地点 地图")
        icon(MiuixIcons.Symbol.Compass, "指南针", "方向 导航")
        icon(MiuixIcons.Symbol.Car, "出行", "汽车")
        icon(MiuixIcons.Symbol.Wallet, "钱包", "支付 卡包")
        icon(MiuixIcons.Symbol.BankCard, "银行卡", "Bank Card 银行 支付 卡片")
        icon(MiuixIcons.Symbol.MiHome, "米家", "Mi Home 主页 桌面")
        icon(MiuixIcons.Symbol.Xiaomi, "小米", "小米标志 品牌")
        icon(MiuixIcons.Symbol.Rocket, "加速", "火箭 提速")
        icon(MiuixIcons.Symbol.CoolingFan, "散热", "Cooling Fan 风扇")
        icon(MiuixIcons.Symbol.Router, "路由器", "路由 无线网络")
        icon(MiuixIcons.Symbol.Alarm, "闹钟", "闹铃 提醒")
        icon(MiuixIcons.Symbol.Timer, "计时器", "计时")
        icon(MiuixIcons.Symbol.Stopwatch, "秒表", "计时")
        icon(MiuixIcons.Symbol.Schedule, "日程", "日历 安排")
        icon(MiuixIcons.Symbol.Date, "日期", "日历 时间")
        icon(MiuixIcons.Symbol.VolumeUp, "音量", "Volume Up")
        icon(MiuixIcons.Symbol.VolumeOff, "静音", "Volume Off 音量")
        icon(MiuixIcons.Symbol.MediaMuted, "媒体静音", "Media Muted 媒体")
        icon(MiuixIcons.Symbol.QuietMode, "勿扰", "Quiet Mode 静音")
        icon(MiuixIcons.Symbol.Mic, "麦克风", "话筒 语音")
        icon(MiuixIcons.Symbol.Recording, "录音", "录屏")
        icon(MiuixIcons.Symbol.Speaker, "扬声器", "音箱 喇叭")
        icon(MiuixIcons.Symbol.Earphones, "耳机", "头戴式耳机 耳麦")
        icon(MiuixIcons.Symbol.GameConsole, "游戏", "Game Console")
        icon(MiuixIcons.Symbol.Tv, "电视", "电视机 影音")
        icon(MiuixIcons.Symbol.Computer, "电脑", "笔记本 电脑设备")
        icon(MiuixIcons.Symbol.PadDevice, "平板", "Pad Device 设备")
        icon(MiuixIcons.Symbol.Keyboard, "键盘", "按键 输入")
        icon(MiuixIcons.Symbol.Mouse, "鼠标", "指针 外设")
        icon(MiuixIcons.Symbol.Usb, "USB", "usb 调试")
        icon(MiuixIcons.Symbol.Printer, "打印", "打印机 文档")
        icon(MiuixIcons.Symbol.Theme, "主题", "主题样式 个性化")
        icon(MiuixIcons.Symbol.Wallpaper, "壁纸", "桌面背景 锁屏壁纸")
        icon(MiuixIcons.Symbol.Widget, "小部件", "桌面组件 卡片")
        icon(MiuixIcons.Symbol.Google, "Google", "谷歌")
        icon(MiuixIcons.Symbol.GoogleLens, "智慧镜头", "Google Lens")
        icon(MiuixIcons.Symbol.Store, "商店", "应用商店 购物袋")
        icon(MiuixIcons.Symbol.Gift, "礼物", "礼品 礼盒")
        icon(MiuixIcons.Symbol.Coupon, "优惠券", "优惠 折扣")
        icon(MiuixIcons.Symbol.Movie, "电影", "影视")
        icon(MiuixIcons.Symbol.Book, "图书", "书 阅读")
        icon(MiuixIcons.Symbol.MindMap, "思维导图", "Mind Map")
        icon(MiuixIcons.Symbol.Tasks, "待办", "任务 清单")
        icon(MiuixIcons.Symbol.Notifications, "通知", "提醒 铃铛")
        icon(MiuixIcons.Symbol.Info, "信息", "详情 提示")
        icon(MiuixIcons.Symbol.Help, "帮助", "帮助中心 问号")
        icon(MiuixIcons.Symbol.Add, "添加", "新增 加号")
        icon(MiuixIcons.Symbol.Ok, "确认", "确定 对勾 完成")
        icon(MiuixIcons.Symbol.Back, "返回", "后退 左箭头")
        icon(MiuixIcons.Symbol.Forward, "前进", "跳转 打开")
        icon(MiuixIcons.Symbol.Menu, "菜单", "导航 抽屉")
        icon(MiuixIcons.Symbol.More, "更多", "更多选项 省略号")
        icon(MiuixIcons.Symbol.Filter, "筛选", "过滤 漏斗")
        icon(MiuixIcons.Symbol.Sort1, "排序", "Sort 1")
        icon(MiuixIcons.Symbol.Layers, "图层", "层级 图层列表")
        icon(MiuixIcons.Symbol.Tune, "调节", "调整 滑块")
        icon(MiuixIcons.Symbol.Log1, "日志", "Log 1")
        icon(MiuixIcons.Symbol.Repair1, "修复", "Repair 1 维护")
        icon(MiuixIcons.Symbol.UniversalRemote, "万能遥控", "Universal Remote 遥控")
        icon(MiuixIcons.Symbol.Satellite, "卫星", "卫星通信 定位")
        icon(MiuixIcons.Symbol.SignalStrength, "信号", "Signal Strength")
    }

    private fun MutableList<MiuixIconEntry>.addAToB() {
        icon(MiuixIcons.Symbol.Abstract, "抽象图案", "棋盘格 方格 透明背景")
        icon(MiuixIcons.Symbol.Ac, "全部清零", "计算器 清除 归零")
        icon(MiuixIcons.Symbol.AccessControl, "Access Control", "控制 门禁 门卡 钥匙")
        icon(MiuixIcons.Symbol.AccountsSync, "Accounts Sync", "账号同步 账户同步 用户")
        icon(MiuixIcons.Symbol.Activity, "Activity", "活动 动态 时钟")
        icon(MiuixIcons.Symbol.AddBookmark, "Add Bookmark", "书签 添加书签")
        icon(MiuixIcons.Symbol.AddCircle, "Add Circle", "添加 圆圈 加号")
        icon(MiuixIcons.Symbol.AddDescription, "添加描述", "Add Description 说明 写作 魔法笔")
        icon(MiuixIcons.Symbol.AddFolder, "Add Folder", "文件夹 新建文件夹 添加")
        icon(MiuixIcons.Symbol.AddImage, "添加图片", "Add Image 插入照片 相册 加号")
        icon(MiuixIcons.Symbol.AddMarker, "Add Marker", "添加标记 旗帜")
        icon(MiuixIcons.Symbol.AddMarkerFill, "实心标记", "Add Marker Fill 添加标记 旗帜 标旗")
        icon(MiuixIcons.Symbol.AddSetCircleBottom, "Add Set Circle Bottom", "添加 加号")
        icon(MiuixIcons.Symbol.AddWindow, "Add Window", "窗口 小窗 新建窗口 添加")
        icon(MiuixIcons.Symbol.Address, "Address", "地址 导航 位置")
        icon(MiuixIcons.Symbol.AfterSalesPolicy, "After Sales Policy", "售后政策 保修")
        icon(MiuixIcons.Symbol.AiCall, "Ai Call", "智能 ai 智能通话 AI电话")
        icon(MiuixIcons.Symbol.AiImageGeneration, "AI绘图", "Ai Image Generation 智能生图 生成图片 图片生成 文生图")
        icon(MiuixIcons.Symbol.AiSearch, "AI搜索", "Ai Search 智能搜索 智能查找")
        icon(MiuixIcons.Symbol.AiSummary, "AI摘要", "Ai Summary 智能总结 内容概要")
        icon(MiuixIcons.Symbol.AiVideoGeneration, "AI视频", "Ai Video Generation 智能生成视频 视频生成 文生视频")
        icon(MiuixIcons.Symbol.AiWriting, "Ai Writing", "智能 ai 写作 智能写作")
        icon(MiuixIcons.Symbol.AirQualityExcellentGood, "空气优良", "Air Quality Excellent Good 空气质量 天气 叶子")
        icon(MiuixIcons.Symbol.AirQualityHeavilyPolluted, "重度污染", "Air Quality Heavily Polluted 空气质量 天气 骷髅")
        icon(MiuixIcons.Symbol.AirQualitySlightlyPolluted, "轻度污染", "Air Quality Slightly Polluted 空气质量 天气 口罩")
        icon(MiuixIcons.Symbol.AirplaneMode, "飞行模式", "Airplane Mode 飞机 断网 航空")
        icon(MiuixIcons.Symbol.AlarmMuted, "Alarm Muted", "闹钟 闹钟静音")
        icon(MiuixIcons.Symbol.Album1, "Album 1", "相册 智能相册")
        icon(MiuixIcons.Symbol.Album2, "Album 2", "相册 相簿")
        icon(MiuixIcons.Symbol.AlertCenter, "预警中心", "Alert Center 警报 报警 警灯")
        icon(MiuixIcons.Symbol.AlipaySecurityCheck, "支付宝安全", "Alipay Security Check 支付 安全检测 盾牌")
        icon(MiuixIcons.Symbol.All, "All", "全部 所有")
        icon(MiuixIcons.Symbol.AllPhotos, "全部照片", "All Photos 相册 所有图片")
        icon(MiuixIcons.Symbol.AllSdCardData, "All Sd Card Data", "卡片 存储卡 数据 SD卡")
        icon(MiuixIcons.Symbol.AlwaysOnDisplay, "息屏显示", "Always On Display 熄屏显示 常亮显示 AOD")
        icon(MiuixIcons.Symbol.Android, "安卓", "安卓系统 机器人")
        icon(MiuixIcons.Symbol.AndroidAccessibilitySuite, "无障碍", "Android Accessibility Suite 安卓辅助功能 无障碍套件")
        icon(MiuixIcons.Symbol.Annotation, "Annotation", "批注 注释 标注")
        icon(MiuixIcons.Symbol.AnnotationSettings, "Annotation Settings", "设置 批注设置 标注")
        icon(MiuixIcons.Symbol.AnomalyDetection, "异常检测", "Anomaly Detection 风险 警告 警灯")
        icon(MiuixIcons.Symbol.AnomalyDetectionRepair, "异常修复", "Anomaly Detection Repair 故障 检测 急救箱")
        icon(MiuixIcons.Symbol.Answer, "Answer", "接听 电话 来电")
        icon(MiuixIcons.Symbol.AnswerFill, "接听", "Answer Fill 来电 电话 实心")
        icon(MiuixIcons.Symbol.AntiTracking, "防跟踪", "Anti Tracking 反追踪 隐私保护")
        icon(MiuixIcons.Symbol.AppClone, "应用双开", "App Clone 分身 克隆 多开")
        icon(MiuixIcons.Symbol.AppData, "App Data", "应用数据 存储")
        icon(MiuixIcons.Symbol.AppDataCleanup, "数据清理", "App Data Cleanup 应用数据 清除缓存")
        icon(MiuixIcons.Symbol.AppIntelligentPowerSaving, "智能省电", "App Intelligent Power Saving 应用节电 电池 优化")
        icon(MiuixIcons.Symbol.AppLock, "应用锁", "App Lock 应用加密 隐私 保护")
        icon(MiuixIcons.Symbol.AppPermissionManagement, "应用权限", "App Permission Management 权限管理 授权")
        icon(MiuixIcons.Symbol.AppRecording, "App Recording", "录音 录屏 应用录音")
        icon(MiuixIcons.Symbol.AppReset, "重置应用", "App Reset 还原 恢复默认")
        icon(MiuixIcons.Symbol.AppSettings, "App Settings", "设置 应用设置")
        icon(MiuixIcons.Symbol.AppSpecialCleanup, "专项清理", "App Special Cleanup 应用清理 缓存 扫帚")
        icon(MiuixIcons.Symbol.AppUninstall, "卸载应用", "App Uninstall 删除 移除 垃圾桶")
        icon(MiuixIcons.Symbol.AppUpdate, "应用更新", "App Update 升级 版本")
        icon(MiuixIcons.Symbol.AreaConversion, "Area Conversion", "面积换算 单位转换")
        icon(MiuixIcons.Symbol.ArrivedAtLocation, "到达地点", "Arrived At Location 位置 定位 抵达")
        icon(MiuixIcons.Symbol.ArrowDown, "Arrow Down", "向下箭头 下箭头")
        icon(MiuixIcons.Symbol.ArrowLeft, "向左箭头", "Arrow Left 左箭头 返回 后退")
        icon(MiuixIcons.Symbol.ArrowRight, "向右箭头", "Arrow Right 右箭头 前进 下一步")
        icon(MiuixIcons.Symbol.Attachment, "附件", "回形针 文件 添加附件")
        icon(MiuixIcons.Symbol.Audio, "Audio", "音频")
        icon(MiuixIcons.Symbol.AuthenticityCheck, "Authenticity Check", "真伪查询 防伪验证")
        icon(MiuixIcons.Symbol.AutoBrightness, "自动亮度", "Auto Brightness 屏幕 亮度调节")
        icon(MiuixIcons.Symbol.AutoBrightnessControlCenter, "自动调光", "Auto Brightness Control Center 控制中心 自动亮度 太阳")
        icon(MiuixIcons.Symbol.AutomaticTask, "自动任务", "Automatic Task 自动化 定时任务 清单")
        icon(MiuixIcons.Symbol.Awareness, "感知", "环境感知 无线 雷达")
        icon(MiuixIcons.Symbol.Background, "Background", "背景 调色板")
        icon(MiuixIcons.Symbol.Backspace, "退格", "删除 清除 键盘")
        icon(MiuixIcons.Symbol.BackspaceFill, "实心退格", "Backspace Fill 删除 清除 键盘")
        icon(MiuixIcons.Symbol.BackupData, "Backup Data", "备份 备份数据")
        icon(MiuixIcons.Symbol.BackupFill, "实心备份", "Backup Fill 数据备份 图层")
        icon(MiuixIcons.Symbol.BankCardFill, "实心银行卡", "Bank Card Fill 银行 支付 卡片 信用卡 Bank Cards")
        icon(MiuixIcons.Symbol.BatteryLine, "电池轮廓", "Battery Line 电量 空电池 电源")
        icon(MiuixIcons.Symbol.BatteryNew100Charging, "Battery New 100 Charging", "电池 电量 充电 100%")
        icon(MiuixIcons.Symbol.BatteryNew100Normal, "Battery New 100 Normal", "电池 电量 100%")
        icon(MiuixIcons.Symbol.BatteryNew10Charging, "Battery New 10 Charging", "电池 电量 充电 10%")
        icon(MiuixIcons.Symbol.BatteryNew10Normal, "Battery New 10 Normal", "电池 电量 10%")
        icon(MiuixIcons.Symbol.BatteryNew20Charging, "Battery New 20 Charging", "电池 电量 充电 20%")
        icon(MiuixIcons.Symbol.BatteryNew20Normal, "Battery New 20 Normal", "电池 电量 20%")
        icon(MiuixIcons.Symbol.BatteryNew30Charging, "Battery New 30 Charging", "电池 电量 充电 30%")
        icon(MiuixIcons.Symbol.BatteryNew30Normal, "Battery New 30 Normal", "电池 电量 30%")
        icon(MiuixIcons.Symbol.BatteryNew40Charging, "Battery New 40 Charging", "电池 电量 充电 40%")
        icon(MiuixIcons.Symbol.BatteryNew40Normal, "Battery New 40 Normal", "电池 电量 40%")
        icon(MiuixIcons.Symbol.BatteryNew50Charging, "Battery New 50 Charging", "电池 电量 充电 50%")
        icon(MiuixIcons.Symbol.BatteryNew50Normal, "Battery New 50 Normal", "电池 电量 50%")
        icon(MiuixIcons.Symbol.BatteryNew60Charging, "Battery New 60 Charging", "电池 电量 充电 60%")
        icon(MiuixIcons.Symbol.BatteryNew60Normal, "Battery New 60 Normal", "电池 电量 60%")
        icon(MiuixIcons.Symbol.BatteryNew70Charging, "Battery New 70 Charging", "电池 电量 充电 70%")
        icon(MiuixIcons.Symbol.BatteryNew70Normal, "Battery New 70 Normal", "电池 电量 70%")
        icon(MiuixIcons.Symbol.BatteryNew80Charging, "Battery New 80 Charging", "电池 电量 充电 80%")
        icon(MiuixIcons.Symbol.BatteryNew80Normal, "Battery New 80 Normal", "电池 电量 80%")
        icon(MiuixIcons.Symbol.BatteryNew90Charging, "Battery New 90 Charging", "电池 电量 充电 90%")
        icon(MiuixIcons.Symbol.BatteryNew90Normal, "Battery New 90 Normal", "电池 电量 90%")
        icon(MiuixIcons.Symbol.BatteryProtection, "电池保护", "Battery Protection 充电 电量 盾牌")
        icon(MiuixIcons.Symbol.BillBankStatement, "银行账单", "Bill Bank Statement 对账单 账单明细 收据")
        icon(MiuixIcons.Symbol.BiologicalDisasters, "生物灾害", "Biological Disasters 虫害 害虫 预警")
        icon(MiuixIcons.Symbol.Blacklist, "Blacklist", "黑名单 拦截")
        icon(MiuixIcons.Symbol.BlacklistFill, "黑名单", "Blacklist Fill 屏蔽 拦截 联系人 实心")
        icon(MiuixIcons.Symbol.BlinkingPrompt, "Blinking Prompt", "闪烁提示 提醒")
        icon(MiuixIcons.Symbol.Blizzard, "暴雪", "大雪 雪花 天气 预警")
        icon(MiuixIcons.Symbol.BlockReject, "拒接", "Block Reject 拦截电话 挂断 来电")
        icon(MiuixIcons.Symbol.Blocklist, "Blocklist", "黑名单 屏蔽 拦截")
        icon(MiuixIcons.Symbol.BluetoothConnected, "蓝牙已连接", "Bluetooth Connected 蓝牙连接 配对")
        icon(MiuixIcons.Symbol.BluetoothHeadphones, "Bluetooth Headphones", "蓝牙 蓝牙耳机")
        icon(MiuixIcons.Symbol.BluetoothMediaDevice, "Bluetooth Media Device", "蓝牙 媒体 设备 蓝牙音箱")
        icon(MiuixIcons.Symbol.BluetoothTransfer, "蓝牙传输", "Bluetooth Transfer 蓝牙分享 发送")
        icon(MiuixIcons.Symbol.BmiCalculator, "Bmi Calculator", "计算器 体重指数 身高体重")
        icon(MiuixIcons.Symbol.BodySensor, "人体传感器", "Body Sensor 人体感应 动作检测")
        icon(MiuixIcons.Symbol.Bold, "粗体", "加粗 文字 字体")
        icon(MiuixIcons.Symbol.BookCourseSchedule, "Book Course Schedule", "书 阅读 日程 课程表 课表")
        icon(MiuixIcons.Symbol.BookmarkFill, "实心书签", "Bookmark Fill 书签 已收藏 标记 Bookmark Selected")
        icon(MiuixIcons.Symbol.Bookmarked, "Bookmarked", "已加书签 收藏")
        icon(MiuixIcons.Symbol.BorderlessCanvas, "Borderless Canvas", "无边画布 虚线框")
        icon(MiuixIcons.Symbol.BottomSplitScreen1, "Bottom Split Screen 1", "分屏 屏幕 截屏")
        icon(MiuixIcons.Symbol.BottomSplitScreen2, "Bottom Split Screen 2", "分屏 屏幕 截屏")
        icon(MiuixIcons.Symbol.BrowsingHistory, "浏览历史", "Browsing History 浏览记录 网页 历史记录")
        icon(MiuixIcons.Symbol.BurstShot, "Burst Shot", "连拍 拍照")
        icon(MiuixIcons.Symbol.Bus, "公交车", "巴士 公共交通 出行")
    }

    private fun MutableList<MiuixIconEntry>.addCToE() {
        icon(MiuixIcons.Symbol.CallHistory, "通话记录", "Call History 电话 历史 来电 去电")
        icon(MiuixIcons.Symbol.CallOutMenu, "Call Out Menu", "菜单 展开 收起")
        icon(MiuixIcons.Symbol.CallRecording, "Call Recording", "录音 录屏 通话录音")
        icon(MiuixIcons.Symbol.Calories, "Calories", "卡路里 热量 火焰")
        icon(MiuixIcons.Symbol.CameraMode, "摄像模式", "Camera Mode 相机 录像 电影 摄影机")
        icon(MiuixIcons.Symbol.CameraPhone, "Camera Phone", "相机 拍照 电话 手机")
        icon(MiuixIcons.Symbol.CarCrashDetection, "碰撞检测", "Car Crash Detection 车祸 汽车 事故 救援")
        icon(MiuixIcons.Symbol.Card12, "Card 12", "卡片 卡1 手机卡 SIM卡")
        icon(MiuixIcons.Symbol.Card1SelectedPlus, "Card 1 Selected Plus", "卡片 卡1 添加 SIM卡")
        icon(MiuixIcons.Symbol.Card22, "Card 22", "卡片 卡2 手机卡 SIM卡")
        icon(MiuixIcons.Symbol.Card2SelectedPlus, "Card 2 Selected Plus", "卡片 卡2 添加 SIM卡")
        icon(MiuixIcons.Symbol.Carrier, "Carrier", "运营商 手机卡 SIM卡")
        icon(MiuixIcons.Symbol.CenterAlign, "居中对齐", "Center Align 文字 排版 段落")
        icon(MiuixIcons.Symbol.CharacterReference, "人物参考", "Character Reference 人像 角色 头像")
        icon(MiuixIcons.Symbol.ChargingCase, "Charging Case", "充电盒 耳机盒")
        icon(MiuixIcons.Symbol.ChatInformation, "聊天信息", "Chat Information 消息 对话 详情")
        icon(MiuixIcons.Symbol.CheckmarkWithCircleBottom, "圆圈对勾", "Checkmark With Circle Bottom 确认 完成 勾选 正确")
        icon(MiuixIcons.Symbol.ChevronBackward, "Chevron Backward", "向左 返回 上一步")
        icon(MiuixIcons.Symbol.ChevronForward, "Chevron Forward", "向右 前进 下一步")
        icon(MiuixIcons.Symbol.Child, "Child", "儿童 孩子 笑脸")
        icon(MiuixIcons.Symbol.ChildSafetyMode, "Child Safety Mode", "儿童安全模式 幼苗")
        icon(MiuixIcons.Symbol.CinematicEffect, "Cinematic Effect", "电影效果 视频")
        icon(MiuixIcons.Symbol.CircleSearch, "圈选搜索", "Circle Search 画圈 圈搜 查找")
        icon(MiuixIcons.Symbol.Cleanup, "垃圾清理", "扫帚 清扫")
        icon(MiuixIcons.Symbol.ClippingBoard, "剪贴板", "Clipping Board 剪切板 粘贴板 复制")
        icon(MiuixIcons.Symbol.Close1, "Close 1", "关闭 取消 叉号")
        icon(MiuixIcons.Symbol.Close2, "Close 2", "关闭 电源 开关")
        icon(MiuixIcons.Symbol.Close3, "Close 3", "关闭 删除 叉号")
        icon(MiuixIcons.Symbol.CloseRecording, "关闭录音", "Close Recording 停止录制 取消 叉号")
        icon(MiuixIcons.Symbol.CloseSetCircleBottom, "Close Set Circle Bottom", "关闭 取消 叉号")
        icon(MiuixIcons.Symbol.CloseVideo, "关闭视频", "Close Video 摄像头 禁用 录像")
        icon(MiuixIcons.Symbol.CloudCloudDrive, "云盘", "Cloud Cloud Drive 云端 存储 网盘")
        icon(MiuixIcons.Symbol.CloudDownload, "云下载", "Cloud Download 云端 下载 云盘")
        icon(MiuixIcons.Symbol.CloudService, "云服务", "Cloud Service 云端 云空间 同步")
        icon(MiuixIcons.Symbol.ColdWave, "寒潮", "Cold Wave 低温 降温 冰冻 天气 预警")
        icon(MiuixIcons.Symbol.CollapseList, "Collapse List", "收起列表 折叠 向上")
        icon(MiuixIcons.Symbol.ColorFilter, "滤镜", "Color Filter 颜色 色彩 调色")
        icon(MiuixIcons.Symbol.ColorPicker, "取色器", "Color Picker 吸管 颜色 取色笔")
        icon(MiuixIcons.Symbol.CombinationPassword, "混合密码", "Combination Password 组合密码 字母 数字 解锁")
        icon(MiuixIcons.Symbol.Community, "Community", "社区 论坛 消息")
        icon(MiuixIcons.Symbol.Compress, "Compress", "压缩 压缩包 文件")
        icon(MiuixIcons.Symbol.CompressedFile, "压缩包", "Compressed File 压缩文件 解压 拉链 zip")
        icon(MiuixIcons.Symbol.ComputerBackupRestore, "Computer Backup Restore", "电脑 备份 恢复数据")
        icon(MiuixIcons.Symbol.ComputingPowerSharing, "算力共享", "Computing Power Sharing 计算 协作 分享")
        icon(MiuixIcons.Symbol.Concise, "精简", "简洁 文本缩写 摘要")
        icon(MiuixIcons.Symbol.ConnectionSpeed, "Connection Speed", "连接速度 网速 测速")
        icon(MiuixIcons.Symbol.ContactsBook, "Contacts Book", "联系人 书 阅读 通讯录")
        icon(MiuixIcons.Symbol.ContactsCircle, "Contacts Circle", "联系人 头像 用户")
        icon(MiuixIcons.Symbol.ControllerBatteryLevel, "手柄电量", "Controller Battery Level 控制器 遥控器 电池")
        icon(MiuixIcons.Symbol.ConversationCallLog, "对话记录", "Conversation Call Log 通话记录 聊天 消息")
        icon(MiuixIcons.Symbol.Convert, "转换", "切换 交换 格式")
        icon(MiuixIcons.Symbol.ConvertFile, "Convert File", "文件 文件转换")
        icon(MiuixIcons.Symbol.ConvertToGif, "Convert To Gif", "转动图 图片转换")
        icon(MiuixIcons.Symbol.CoolFeatures, "Cool Features", "特色功能 皇冠")
        icon(MiuixIcons.Symbol.CopyEditPoint, "Copy Edit Point", "复制 编辑")
        icon(MiuixIcons.Symbol.CoverDisplay, "Cover Display", "显示 屏幕 外屏 显示屏")
        icon(MiuixIcons.Symbol.Create, "Create", "创建 创作 花朵")
        icon(MiuixIcons.Symbol.CreditSelection, "Credit Selection", "信用 选中 勾选")
        icon(MiuixIcons.Symbol.Currency, "Currency", "货币 金钱 美元")
        icon(MiuixIcons.Symbol.CurrencyConversion, "Currency Conversion", "汇率换算 货币转换")
        icon(MiuixIcons.Symbol.Custom, "Custom", "自定义 编辑 铅笔")
        icon(MiuixIcons.Symbol.Cutout, "Cutout", "抠图 裁剪")
        icon(MiuixIcons.Symbol.Cycle, "Cycle", "周期 循环 花朵")
        icon(MiuixIcons.Symbol.Cycling, "骑行", "自行车 单车 运动")
        icon(MiuixIcons.Symbol.DailySelection, "Daily Selection", "每日精选 日历")
        icon(MiuixIcons.Symbol.Data, "Data", "数据 存储 硬盘")
        icon(MiuixIcons.Symbol.DecorationMaintenance, "Decoration Maintenance", "装修 维修 刷子")
        icon(MiuixIcons.Symbol.DecreaseIndent, "减少缩进", "Decrease Indent 左移 段落 排版")
        icon(MiuixIcons.Symbol.DeepCleanup, "深度清理", "Deep Cleanup 垃圾清理 存储 铲子")
        icon(MiuixIcons.Symbol.DeepThinking, "深度思考", "Deep Thinking 智能 推理 AI")
        icon(MiuixIcons.Symbol.DefenseGuide, "防御指南", "Defense Guide 防灾 避险 指南针")
        icon(MiuixIcons.Symbol.DeletedApps, "Deleted Apps", "已删除应用 卸载 垃圾桶")
        icon(MiuixIcons.Symbol.DenseFog, "大雾", "Dense Fog 浓雾 天气 预警")
        icon(MiuixIcons.Symbol.Desktop, "Desktop", "桌面 首页 房子")
        icon(MiuixIcons.Symbol.Device, "Device", "设备")
        icon(MiuixIcons.Symbol.DeviceMigration, "设备迁移", "Device Migration 换机 数据搬家 传输")
        icon(MiuixIcons.Symbol.DigitalStatistics, "Digital Statistics", "数据统计 柱状图")
        icon(MiuixIcons.Symbol.Disconnect, "断开连接", "断开链接 取消关联 断链")
        icon(MiuixIcons.Symbol.Discount, "Discount", "折扣 优惠 价签")
        icon(MiuixIcons.Symbol.Dislike, "不喜欢", "点踩 差评 反对")
        icon(MiuixIcons.Symbol.DislikeSelected, "Dislike Selected", "已点踩 不喜欢 差评")
        icon(MiuixIcons.Symbol.Divide, "除号", "除法 计算器 运算")
        icon(MiuixIcons.Symbol.Divider, "分隔线", "分割线 分界线 分页")
        icon(MiuixIcons.Symbol.DoNotDisturbModeMoon, "勿扰模式", "Do Not Disturb Mode Moon 免打扰 静音 月亮")
        icon(MiuixIcons.Symbol.DocumentSummary, "文档摘要", "Document Summary 文件总结 内容提取 AI")
        icon(MiuixIcons.Symbol.Dolby, "杜比", "杜比全景声 音效 音频")
        icon(MiuixIcons.Symbol.Doodle, "涂鸦", "手写 绘画 笔迹")
        icon(MiuixIcons.Symbol.DoodlePen, "Doodle Pen", "涂鸦笔 画笔 手绘")
        icon(MiuixIcons.Symbol.Down, "向下", "下箭头 向下箭头 下降")
        icon(MiuixIcons.Symbol.Draw, "绘制", "绘画 手绘 画笔 签字")
        icon(MiuixIcons.Symbol.DrawerListHandle, "Drawer List Handle", "抽屉 列表 菜单")
        icon(MiuixIcons.Symbol.Drought, "干旱", "高温 天气 灾害 预警")
        icon(MiuixIcons.Symbol.DualWiFiAcceleration, "双Wi-Fi", "Dual Wi Fi Acceleration 双无线 网络加速 双路 wifi")
        icon(MiuixIcons.Symbol.DuplicateFileCompression, "重复文件", "Duplicate File Compression 重复文件压缩 去重 清理")
        icon(MiuixIcons.Symbol.ECard, "E Card", "卡片 电子卡")
        icon(MiuixIcons.Symbol.ESim, "电子SIM卡", "E Sim 虚拟卡 手机卡 嵌入式卡")
        icon(MiuixIcons.Symbol.EarphoneBatteryLevel, "耳机电量", "Earphone Battery Level 蓝牙耳机 电池")
        icon(MiuixIcons.Symbol.EarphonesDisabled, "Earphones Disabled", "耳机 耳机禁用")
        icon(MiuixIcons.Symbol.EarphonesWithMicrophone, "Earphones With Microphone", "耳机 耳麦 麦克风")
        icon(MiuixIcons.Symbol.EarthquakeWarning, "地震预警", "Earthquake Warning 地震警报 防震 避险")
        icon(MiuixIcons.Symbol.EarthquakeWarningBadge, "地震警示", "Earthquake Warning Badge 地震预警 标志 三角 警告")
        icon(MiuixIcons.Symbol.EditSelection, "Edit Selection", "编辑")
        icon(MiuixIcons.Symbol.EditSubtitle, "Edit Subtitle", "编辑 编辑字幕")
        icon(MiuixIcons.Symbol.EducationTraining, "Education Training", "教育 培训 学习 学士帽")
        icon(MiuixIcons.Symbol.EmergencyAlertAssistance, "紧急救援", "Emergency Alert Assistance 紧急求助 报警 定位 SOS")
        icon(MiuixIcons.Symbol.Equals, "等号", "等于 计算器 运算")
        icon(MiuixIcons.Symbol.Error1, "Error 1", "错误 警告 感叹号")
        icon(MiuixIcons.Symbol.Error2, "Error 2", "错误 警告 感叹号")
        icon(MiuixIcons.Symbol.ErrorCorrection, "Error Correction", "纠错 更正 搜索")
        icon(MiuixIcons.Symbol.EvenNumberLicensePlateRestriction, "Even Number License Plate Restriction", "双号限行 车牌限行")
        icon(MiuixIcons.Symbol.Expand, "扩写", "展开 文本 编辑")
        icon(MiuixIcons.Symbol.ExpandLess, "Expand Less", "收起 缩小 折叠")
        icon(MiuixIcons.Symbol.ExpandList, "Expand List", "展开列表 向下")
        icon(MiuixIcons.Symbol.ExpandMore1, "Expand More 1", "展开 更多 放大")
        icon(MiuixIcons.Symbol.ExpandMore2, "Expand More 2", "展开 更多 上下")
        icon(MiuixIcons.Symbol.ExpandSetCircleBottom, "Expand Set Circle Bottom", "展开 向下")
        icon(MiuixIcons.Symbol.ExpressDelivery, "快递", "Express Delivery 物流 包裹 纸箱 配送")
        icon(MiuixIcons.Symbol.ExpressDeliveryTakeout, "Express Delivery Takeout", "快递 外卖 配送")
        icon(MiuixIcons.Symbol.Extend, "扩展", "延伸 屏幕 窗口")
        icon(MiuixIcons.Symbol.Extract, "Extract", "提取文字 文本识别 OCR")
        icon(MiuixIcons.Symbol.EyeProtectionFill, "护眼模式", "Eye Protection Fill 眼睛 护眼 显示 实心")
    }

    private fun MutableList<MiuixIconEntry>.addFToL() {
        icon(MiuixIcons.Symbol.Face, "Face", "人脸 面容 笑脸")
        icon(MiuixIcons.Symbol.FaceId, "人脸识别", "Face Id 面容解锁 刷脸 人脸密码 笑脸")
        icon(MiuixIcons.Symbol.Facebook, "脸书", "社交 网络 脸谱")
        icon(MiuixIcons.Symbol.FamilyGuardian, "家人守护", "Family Guardian 家庭 关爱 保护 爱心")
        icon(MiuixIcons.Symbol.FamilySecurity, "家庭安全", "Family Security 安防 房子 家庭保护")
        icon(MiuixIcons.Symbol.FastCharging, "快速充电", "Fast Charging 快充 闪电 电源")
        icon(MiuixIcons.Symbol.FastChargingInProgress, "快充中", "Fast Charging In Progress 快速充电 电池 闪充 电量")
        icon(MiuixIcons.Symbol.FastForward, "快进", "Fast Forward 快进15秒 前进 播放 跳过")
        icon(MiuixIcons.Symbol.FavoritesFill, "Favorites Fill", "喜爱 收藏 实心爱心")
        icon(MiuixIcons.Symbol.Feedback1, "Feedback 1", "反馈 帮助 问号")
        icon(MiuixIcons.Symbol.Feedback2, "Feedback 2", "反馈 帮助 问号")
        icon(MiuixIcons.Symbol.FifthGenerationFill, "5G网络", "Fifth Generation Fill 移动网络 信号 第五代 实心")
        icon(MiuixIcons.Symbol.FifthGenerationLine, "5G轮廓", "Fifth Generation Line 移动网络 信号 第五代 空心")
        icon(MiuixIcons.Symbol.FileClose, "关闭文件", "File Close 文件夹 禁用 文档")
        icon(MiuixIcons.Symbol.FileDownloads, "File Downloads", "文件 文件下载")
        icon(MiuixIcons.Symbol.FileFill, "实心文件", "File Fill 文档 纸张")
        icon(MiuixIcons.Symbol.FilePackage, "文件包", "File Package 公文包 文件管理 箱子")
        icon(MiuixIcons.Symbol.Financial, "Financial", "金融 理财 金钱")
        icon(MiuixIcons.Symbol.FindDevice, "查找设备", "Find Device 找手机 搜索 定位")
        icon(MiuixIcons.Symbol.FindFile, "查找文件", "Find File 搜索 文档 文件夹")
        icon(MiuixIcons.Symbol.FindGames, "查找游戏", "Find Games 搜索 游戏手柄 游戏中心")
        icon(MiuixIcons.Symbol.FindText, "查找文本", "Find Text 搜索文字 放大镜")
        icon(MiuixIcons.Symbol.FitToScreen, "Fit To Screen", "屏幕 截屏 适应屏幕 缩放")
        icon(MiuixIcons.Symbol.FitToSize, "适应大小", "Fit To Size 缩放 放大 全屏 四角")
        icon(MiuixIcons.Symbol.FlashlightFill, "实心手电筒", "Flashlight Fill 照明 闪光灯")
        icon(MiuixIcons.Symbol.FlipPhone, "Flip Phone", "电话 手机 翻转手机")
        icon(MiuixIcons.Symbol.FlipRight, "Flip Right", "向右旋转 右转 翻转")
        icon(MiuixIcons.Symbol.FocusMode, "专注模式", "Focus Mode 冥想 禅定 静心")
        icon(MiuixIcons.Symbol.FocusModeFill, "实心专注", "Focus Mode Fill 专注模式 冥想 禅定 静心")
        icon(MiuixIcons.Symbol.FolderFill, "Folder Fill", "文件夹")
        icon(MiuixIcons.Symbol.FoldingScreenMyDevice, "Folding Screen My Device", "屏幕 截屏 设备 折叠屏")
        icon(MiuixIcons.Symbol.FontSizeWeight, "字体大小", "Font Size Weight 字号 字重 粗细 文字")
        icon(MiuixIcons.Symbol.ForceCleanup, "强力清理", "Force Cleanup 强制清理 垃圾 扫帚 盾牌")
        icon(MiuixIcons.Symbol.ForestDisasters, "森林灾害", "Forest Disasters 树木 森林防火 预警")
        icon(MiuixIcons.Symbol.FreezePanes, "Freeze Panes", "冻结窗格 表格")
        icon(MiuixIcons.Symbol.FrequentlyUsed, "Frequently Used", "常用 置顶 图钉")
        icon(MiuixIcons.Symbol.Friendly, "友好", "微笑 笑脸 亲切 表情")
        icon(MiuixIcons.Symbol.Frost, "霜冻", "天气 降温 低温 预警")
        icon(MiuixIcons.Symbol.FullScreen, "Full Screen", "屏幕 截屏 全屏 放大")
        icon(MiuixIcons.Symbol.Gale, "大风", "狂风 风向 天气 预警")
        icon(MiuixIcons.Symbol.GeneratePdf, "Generate Pdf", "生成文档 导出")
        icon(MiuixIcons.Symbol.GeologicalDisasters, "地质灾害", "Geological Disasters 山体滑坡 落石 预警")
        icon(MiuixIcons.Symbol.GesturePassword, "Gesture Password", "密码 手势密码 解锁")
        icon(MiuixIcons.Symbol.GetEarthquakeInfo, "获取震情", "Get Earthquake Info 地震信息 地震消息 预警")
        icon(MiuixIcons.Symbol.Gif, "Gif", "动图 动画")
        icon(MiuixIcons.Symbol.Glasses, "Glasses", "眼镜 墨镜")
        icon(MiuixIcons.Symbol.GridView, "Grid View", "网格视图 宫格")
        icon(MiuixIcons.Symbol.Gst, "消费税", "商品服务税 税费 发票 票据")
        icon(MiuixIcons.Symbol.Hail, "冰雹", "天气 降水 预警")
        icon(MiuixIcons.Symbol.HandwritingCalculator, "Handwriting Calculator", "计算器 手写计算")
        icon(MiuixIcons.Symbol.HangUp, "Hang Up", "挂断 拒接 电话")
        icon(MiuixIcons.Symbol.HapticIntensity, "Haptic Intensity", "触感强度 震动 触觉")
        icon(MiuixIcons.Symbol.Harassment, "骚扰", "骚扰电话 恶意 恶魔")
        icon(MiuixIcons.Symbol.HarassmentBlocking, "骚扰拦截", "Harassment Blocking 屏蔽 来电 盾牌")
        icon(MiuixIcons.Symbol.Hd, "Hd", "高清 画质")
        icon(MiuixIcons.Symbol.HdCalling, "高清通话", "Hd Calling 高清电话 语音 来电")
        icon(MiuixIcons.Symbol.Heading1, "一级标题", "Heading 1 标题1 字体 排版 H1")
        icon(MiuixIcons.Symbol.Heading2, "二级标题", "Heading 2 标题2 字体 排版 H2")
        icon(MiuixIcons.Symbol.Heading3, "三级标题", "Heading 3 标题3 字体 排版 H3")
        icon(MiuixIcons.Symbol.HealthyPhoneUsage, "Healthy Phone Usage", "电话 手机 健康使用手机 屏幕时间")
        icon(MiuixIcons.Symbol.HearingAid, "Hearing Aid", "助听器 听力 耳朵")
        icon(MiuixIcons.Symbol.HeavyPrecipitationOccurring, "强降水", "Heavy Precipitation Occurring 暴雨 大雨 水滴 天气")
        icon(MiuixIcons.Symbol.HiddenCameraDetection, "偷拍检测", "Hidden Camera Detection 隐藏摄像头 防偷拍 扫描")
        icon(MiuixIcons.Symbol.Hide, "Hide", "隐藏")
        icon(MiuixIcons.Symbol.HideSpeakerLabel, "Hide Speaker Label", "隐藏 扬声器 隐藏发言人标签")
        icon(MiuixIcons.Symbol.HighBatteryTemperature, "电池过热", "High Battery Temperature 电池高温 温度 过热警告")
        icon(MiuixIcons.Symbol.HighBrightness, "高亮度", "High Brightness 屏幕 亮度 太阳")
        icon(MiuixIcons.Symbol.HighRisk, "高风险", "High Risk 危险 警告 骷髅")
        icon(MiuixIcons.Symbol.HighRiskCall, "High Risk Call", "高风险来电 诈骗电话 警告")
        icon(MiuixIcons.Symbol.HighTemperature, "高温", "High Temperature 炎热 温度 天气 预警")
        icon(MiuixIcons.Symbol.HighlighterPen, "Highlighter Pen", "荧光笔 高亮 标记")
        icon(MiuixIcons.Symbol.HoldCall, "通话保持", "Hold Call 电话 暂停 等待")
        icon(MiuixIcons.Symbol.HorizontalSplit, "Horizontal Split", "分屏")
        icon(MiuixIcons.Symbol.HotspotNetwork, "热点网络", "Hotspot Network 个人热点 无线 共享 wifi")
        icon(MiuixIcons.Symbol.HtmlViewer, "Html Viewer", "网页查看器 代码")
        icon(MiuixIcons.Symbol.HybridPasswordWithFrame, "Hybrid Password With Frame", "密码 混合密码 解锁")
        icon(MiuixIcons.Symbol.IcMultiSplitScreen, "Ic Multi Split Screen", "分屏 屏幕 截屏")
        icon(MiuixIcons.Symbol.IcReference, "Ic Reference", "引用 参考 箭头")
        icon(MiuixIcons.Symbol.IcSmallWindow, "Ic Small Window", "小窗 窗口")
        icon(MiuixIcons.Symbol.IcSmallWindowLandscape, "Ic Small Window Landscape", "小窗 窗口 横屏")
        icon(MiuixIcons.Symbol.IcSplitScreenHorizontal, "Ic Split Screen Horizontal", "分屏 屏幕 截屏 左右分屏")
        icon(MiuixIcons.Symbol.IcSplitScreenVertical, "Ic Split Screen Vertical", "分屏 屏幕 截屏 上下分屏")
        icon(MiuixIcons.Symbol.IcVerticalDomainNavigation, "步行导航", "Ic Vertical Domain Navigation 行人 步行 路线")
        icon(MiuixIcons.Symbol.IdCard, "Id Card", "卡片 身份证 证件")
        icon(MiuixIcons.Symbol.ImagePrinting, "图片打印", "Image Printing 照片 打印机 相片")
        icon(MiuixIcons.Symbol.Import, "Import", "导入 输入")
        icon(MiuixIcons.Symbol.IncreaseIndent, "增加缩进", "Increase Indent 右移 段落 排版")
        icon(MiuixIcons.Symbol.IndoorSports, "Indoor Sports", "室内运动 健身")
        icon(MiuixIcons.Symbol.InfoFill, "信息提示", "Info Fill 详情 说明 实心")
        icon(MiuixIcons.Symbol.InsertShape, "插入形状", "Insert Shape 图形 矩形 圆形")
        icon(MiuixIcons.Symbol.InsertText, "插入文字", "Insert Text 文本 输入 编辑")
        icon(MiuixIcons.Symbol.Install, "Install", "安装 应用 安装包")
        icon(MiuixIcons.Symbol.InstallationPackageCleanup, "安装包清理", "Installation Package Cleanup 应用 安装文件 垃圾 APK")
        icon(MiuixIcons.Symbol.InsufficientCloudStorageSpace, "Insufficient Cloud Storage Space", "云 云盘 云存储空间不足")
        icon(MiuixIcons.Symbol.InsuranceFinance, "Insurance Finance", "保险 金融 理财")
        icon(MiuixIcons.Symbol.IpAddress, "Ip Address", "网络地址 定位")
        icon(MiuixIcons.Symbol.Iphone, "Iphone", "苹果手机")
        icon(MiuixIcons.Symbol.Italic, "斜体", "倾斜 文字 字体")
        icon(MiuixIcons.Symbol.Item, "Item", "项目 物品")
        icon(MiuixIcons.Symbol.JumpNext, "Jump Next", "跳转 下一项 双箭头")
        icon(MiuixIcons.Symbol.JumpPrevious, "Jump Previous", "跳转 上一项 双箭头")
        icon(MiuixIcons.Symbol.JumpToRecording, "Jump To Recording", "录音 录屏 跳转录音")
        icon(MiuixIcons.Symbol.KeyboardMouseSharing, "Keyboard Mouse Sharing", "键盘 鼠标 键鼠共享")
        icon(MiuixIcons.Symbol.KeyboardStylus, "Keyboard Stylus", "键盘 手写笔")
        icon(MiuixIcons.Symbol.KidsSpace, "儿童空间", "Kids Space 儿童模式 孩子 小孩")
        icon(MiuixIcons.Symbol.LargeFileCleanup, "大文件清理", "Large File Cleanup 存储空间 文件夹 清理")
        icon(MiuixIcons.Symbol.LargeScreenZone, "Large Screen Zone", "屏幕 截屏 大屏专区")
        icon(MiuixIcons.Symbol.Layout, "布局", "排版 窗口 分栏")
        icon(MiuixIcons.Symbol.Leaderboard, "排行榜", "排名 榜单 柱状图")
        icon(MiuixIcons.Symbol.LeftAlign, "左对齐", "Left Align 靠左 文字 排版 段落")
        icon(MiuixIcons.Symbol.LeftEarbud, "Left Earbud", "左耳机 左耳塞")
        icon(MiuixIcons.Symbol.LeftLocation, "离开地点", "Left Location 位置 定位 离开")
        icon(MiuixIcons.Symbol.LeftSplitScreen1, "Left Split Screen 1", "分屏 屏幕 截屏")
        icon(MiuixIcons.Symbol.LeftSplitScreen2, "Left Split Screen 2", "分屏 屏幕 截屏")
        icon(MiuixIcons.Symbol.LeicaMoment, "Leica Moment", "徕卡时刻 拍照")
        icon(MiuixIcons.Symbol.LengthConversion, "Length Conversion", "长度换算 单位转换")
        icon(MiuixIcons.Symbol.Level, "Level", "水平仪 水平尺")
        icon(MiuixIcons.Symbol.LightDarkMode, "深浅模式", "Light Dark Mode 深色模式 浅色模式 暗色 黑暗 夜间")
        icon(MiuixIcons.Symbol.LightningPowerSaving, "闪电省电", "Lightning Power Saving 超级省电 节电 电源")
        icon(MiuixIcons.Symbol.Like, "点赞", "喜欢 拇指 好评")
        icon(MiuixIcons.Symbol.LikeSelected, "Like Selected", "已点赞 喜欢 好评")
        icon(MiuixIcons.Symbol.ListView, "List View", "列表视图 清单")
        icon(MiuixIcons.Symbol.ListenTogether, "一起听", "Listen Together 共享音乐 好友 添加")
        icon(MiuixIcons.Symbol.LoanPromotion, "Loan Promotion", "贷款推广 借款")
        icon(MiuixIcons.Symbol.LocalRedraw, "局部重绘", "Local Redraw 图片编辑 修图 画笔")
        icon(MiuixIcons.Symbol.LocationPositioning, "位置定位", "Location Positioning 定位 地点 地图 图钉 GPS")
        icon(MiuixIcons.Symbol.Log2, "Log 2", "日志")
        icon(MiuixIcons.Symbol.LowBrightness, "低亮度", "Low Brightness 屏幕 亮度 太阳")
        icon(MiuixIcons.Symbol.LunchBreak, "午休", "Lunch Break 休息 茶杯 咖啡")
    }

    private fun MutableList<MiuixIconEntry>.addMToP() {
        icon(MiuixIcons.Symbol.MagicClone, "Magic Clone", "魔法分身 克隆")
        icon(MiuixIcons.Symbol.MagicCutout, "魔法抠图", "Magic Cutout 智能抠图 裁剪 图片编辑")
        icon(MiuixIcons.Symbol.MagicWand, "魔法棒", "Magic Wand 魔杖 特效 图片编辑")
        icon(MiuixIcons.Symbol.MainPrecipitationOccurring, "降水", "Main Precipitation Occurring 降雨 雨量 水滴 天气")
        icon(MiuixIcons.Symbol.Maintenance, "Maintenance", "维修 维护 工具")
        icon(MiuixIcons.Symbol.Man, "男性", "男人 男士 人物")
        icon(MiuixIcons.Symbol.MapAlbum, "Map Album", "相册 地图相册 定位")
        icon(MiuixIcons.Symbol.MarineDisasters, "海洋灾害", "Marine Disasters 海浪 海啸 预警")
        icon(MiuixIcons.Symbol.MarkAllAsRead, "Mark All As Read", "全部已读 标记")
        icon(MiuixIcons.Symbol.MarkAsRead, "Mark As Read", "标为已读 邮件")
        icon(MiuixIcons.Symbol.MarkAsUnread, "Mark As Unread", "标为未读 邮件")
        icon(MiuixIcons.Symbol.MediaSession, "媒体会话", "Media Session 媒体播放 投屏 屏幕")
        icon(MiuixIcons.Symbol.MedicalIdCard, "医疗急救卡", "Medical Id Card 医疗信息 急救 医疗卡")
        icon(MiuixIcons.Symbol.MediumBrightness, "中等亮度", "Medium Brightness 屏幕 亮度 太阳")
        icon(MiuixIcons.Symbol.MeetingNoiseReduction, "会议降噪", "Meeting Noise Reduction 通话降噪 音频 消噪")
        icon(MiuixIcons.Symbol.Membership, "会员", "会员中心 权益 贵宾 VIP")
        icon(MiuixIcons.Symbol.MemoryFunction, "Memory Function", "记忆功能 大脑")
        icon(MiuixIcons.Symbol.Merge, "Merge", "合并 汇合")
        icon(MiuixIcons.Symbol.MeteorologicalDisasters, "气象灾害", "Meteorological Disasters 天气 雷雨 预警")
        icon(MiuixIcons.Symbol.MiTransfer, "小米互传", "Mi Transfer 文件传输 快传 分享")
        icon(MiuixIcons.Symbol.MiVideoEditor, "小米剪辑", "Mi Video Editor 视频编辑 视频剪辑 影片")
        icon(MiuixIcons.Symbol.MicSlash, "Mic Slash", "麦克风 静音 闭麦")
        icon(MiuixIcons.Symbol.Microphone, "Microphone", "麦克风 话筒")
        icon(MiuixIcons.Symbol.MicrophoneMuted, "麦克风静音", "Microphone Muted 话筒 禁麦 闭麦")
        icon(MiuixIcons.Symbol.MiddlePrecipitationOccurring, "中等降水", "Middle Precipitation Occurring 中雨 降雨 水滴 天气")
        icon(MiuixIcons.Symbol.MindMapAddHorizontally, "添加子节点", "Mind Map Add Horizontally 思维导图 水平添加 分支")
        icon(MiuixIcons.Symbol.MindMapAddParallel, "添加同级节点", "Mind Map Add Parallel 思维导图 并列添加 分支")
        icon(MiuixIcons.Symbol.MiniDrama, "Mini Drama", "短剧 视频")
        icon(MiuixIcons.Symbol.MiniGames, "小游戏", "Mini Games 游戏中心 吃豆人")
        icon(MiuixIcons.Symbol.MirrorWindow, "镜像窗口", "Mirror Window 投屏 小窗 屏幕镜像")
        icon(MiuixIcons.Symbol.Moments, "Moments", "时刻 瞬间 回忆")
        icon(MiuixIcons.Symbol.MomentsEditor, "时刻编辑", "Moments Editor 精彩瞬间 照片 相册 编辑")
        icon(MiuixIcons.Symbol.Months, "Months", "月份 日历")
        icon(MiuixIcons.Symbol.MoreCircle, "More Circle", "更多 圆圈 省略号")
        icon(MiuixIcons.Symbol.MoreConnections, "More Connections", "更多连接 互联")
        icon(MiuixIcons.Symbol.MoreContent, "更多内容", "More Content 文字 文本 展开")
        icon(MiuixIcons.Symbol.MoreSettings, "More Settings", "设置 更多设置")
        icon(MiuixIcons.Symbol.MortgageCalculator, "Mortgage Calculator", "计算器 房贷计算")
        icon(MiuixIcons.Symbol.MotionPhoto, "Motion Photo", "照片 动态照片 实况")
        icon(MiuixIcons.Symbol.MotionSicknessRelief, "晕车缓解", "Motion Sickness Relief 防晕车 汽车 出行")
        icon(MiuixIcons.Symbol.MoveFile, "Move File", "文件 移动文件")
        icon(MiuixIcons.Symbol.MultiScreen, "Multi Screen", "屏幕 截屏 多屏")
        icon(MiuixIcons.Symbol.MultiSelect, "Multi Select", "多选 多项选择")
        icon(MiuixIcons.Symbol.MultipleFiles, "多个文件", "Multiple Files 文件叠层 批量 文档")
        icon(MiuixIcons.Symbol.MusicAudio, "音乐音频", "Music Audio 声音 播放 音效")
        icon(MiuixIcons.Symbol.MyDevice, "My Device", "设备 我的设备")
        icon(MiuixIcons.Symbol.MyFeedback, "My Feedback", "我的反馈")
        icon(MiuixIcons.Symbol.MyServices, "My Services", "我的服务 爱心")
        icon(MiuixIcons.Symbol.NameCalculation, "Name Calculation", "姓名计算 名字")
        icon(MiuixIcons.Symbol.NaturalGasSensorCategory, "燃气传感器", "Natural Gas Sensor Category 天然气 燃气报警器 火焰")
        icon(MiuixIcons.Symbol.NetworkAssistant, "网络助手", "Network Assistant 流量管理 上网 网络")
        icon(MiuixIcons.Symbol.NetworkCollaboration, "网络协同", "Network Collaboration 网络共享 互联 加速")
        icon(MiuixIcons.Symbol.NetworkControl, "网络控制", "Network Control 联网管理 数据 流量")
        icon(MiuixIcons.Symbol.NetworkDiagnostics, "网络诊断", "Network Diagnostics 网络检测 故障 排查")
        icon(MiuixIcons.Symbol.NewArrivals, "新品", "New Arrivals 上新 新鲜 推荐")
        icon(MiuixIcons.Symbol.NewMessage, "New Message", "新消息 新短信")
        icon(MiuixIcons.Symbol.NewPhoneNewDevice, "新机", "New Phone New Device 新手机 新设备 换机")
        icon(MiuixIcons.Symbol.NewWindow, "New Window", "窗口 小窗 新建窗口")
        icon(MiuixIcons.Symbol.Next, "Next", "下一步 向右 下一个")
        icon(MiuixIcons.Symbol.NextFill, "下一首", "Next Fill 下一曲 下一段 切歌 实心")
        icon(MiuixIcons.Symbol.NextForward, "Next Forward", "前进 向右箭头")
        icon(MiuixIcons.Symbol.NextLine, "下一曲", "Next Line 下一首 下一段 切歌 线框")
        icon(MiuixIcons.Symbol.NextSetCircleBottom, "Next Set Circle Bottom", "下一步 向右")
        icon(MiuixIcons.Symbol.Nfc, "NFC", "近场通信 感应 刷卡 门禁")
        icon(MiuixIcons.Symbol.NfcLink, "NFC连接", "Nfc Link 近场通信 触碰 感应")
        icon(MiuixIcons.Symbol.NoCallBlockingRecords, "无拦截记录", "No Call Blocking Records 来电拦截 电话 防骚扰")
        icon(MiuixIcons.Symbol.NoCardSelected, "No Card Selected", "卡片 未选卡 手机卡")
        icon(MiuixIcons.Symbol.NoContent, "No Content", "暂无内容 空白文件")
        icon(MiuixIcons.Symbol.NoDrivingRestrictions, "No Driving Restrictions", "不限行 汽车 出行")
        icon(MiuixIcons.Symbol.NoNetwork1, "No Network 1", "网络 无网络 无线断开 wifi")
        icon(MiuixIcons.Symbol.NoNetwork2, "No Network 2", "网络 无网络 蓝牙断开")
        icon(MiuixIcons.Symbol.NoOperation, "No Operation", "无操作 禁止")
        icon(MiuixIcons.Symbol.NoSignal, "无信号", "No Signal 断网 移动网络 信号弱")
        icon(MiuixIcons.Symbol.NoSimCard, "无SIM卡", "No Sim Card 未插卡 手机卡 无卡")
        icon(MiuixIcons.Symbol.NoSunProtectionNeeded, "No Sun Protection Needed", "无需防晒 天气")
        icon(MiuixIcons.Symbol.NoiseCancellation, "降噪", "Noise Cancellation 主动降噪 耳机 消噪")
        icon(MiuixIcons.Symbol.NotInterested, "Not Interested", "不感兴趣 不喜欢 碎心")
        icon(MiuixIcons.Symbol.NotSuitableForCarWash, "Not Suitable For Car Wash", "汽车 出行 不宜洗车 天气")
        icon(MiuixIcons.Symbol.NotSusceptibleToCold, "Not Susceptible To Cold", "不易感冒 天气")
        icon(MiuixIcons.Symbol.Notepad, "记事本", "笔记 便签 备忘录")
        icon(MiuixIcons.Symbol.NotesFill, "Notes Fill", "笔记")
        icon(MiuixIcons.Symbol.NotificationMuted, "Notification Muted", "通知 通知静音")
        icon(MiuixIcons.Symbol.NotificationReminders, "Notification Reminders", "通知 通知提醒 铃铛")
        icon(MiuixIcons.Symbol.NotificationsStatusBar, "Notifications Status Bar", "通知 通知状态栏")
        icon(MiuixIcons.Symbol.NumeralSystemConversion, "Numeral System Conversion", "进制换算 数字转换")
        icon(MiuixIcons.Symbol.NumericPassword, "数字密码", "Numeric Password 数字解锁 口令 密码锁")
        icon(MiuixIcons.Symbol.NumericPasswordWithFrame, "Numeric Password With Frame", "密码 数字密码")
        icon(MiuixIcons.Symbol.OddNumberLicensePlateRestriction, "Odd Number License Plate Restriction", "单号限行 车牌限行")
        icon(MiuixIcons.Symbol.OnThisDay, "On This Day", "历史上的今天 日历 回忆")
        icon(MiuixIcons.Symbol.Online, "在线", "联网 已连接 状态")
        icon(MiuixIcons.Symbol.OpenWithOtherApp, "Open With Other App", "其他应用打开 打开方式")
        icon(MiuixIcons.Symbol.OptimizationBoost, "优化加速", "Optimization Boost 一键加速 火箭 性能 清理")
        icon(MiuixIcons.Symbol.OrderedList, "有序列表", "Ordered List 编号列表 数字 排版")
        icon(MiuixIcons.Symbol.OrientationLock, "方向锁定", "Orientation Lock 屏幕旋转 锁定方向 竖屏锁定")
        icon(MiuixIcons.Symbol.OrientationLockOff, "取消方向锁定", "Orientation Lock Off 自动旋转 屏幕旋转 方向解锁")
        icon(MiuixIcons.Symbol.OutdoorSports, "Outdoor Sports", "户外运动 跑步")
        icon(MiuixIcons.Symbol.OuterScreenApps, "Outer Screen Apps", "屏幕 截屏 外屏应用")
        icon(MiuixIcons.Symbol.OverseasMusic, "Overseas Music", "音乐 海外音乐")
        icon(MiuixIcons.Symbol.Overview, "概览", "总览 概要 首页")
        icon(MiuixIcons.Symbol.PadMyDevice, "Pad My Device", "平板 设备")
        icon(MiuixIcons.Symbol.Page, "页面", "文档 纸张 页码")
        icon(MiuixIcons.Symbol.PageDown, "Page Down", "向下翻页 下一页")
        icon(MiuixIcons.Symbol.PageUp, "Page Up", "向上翻页 上一页")
        icon(MiuixIcons.Symbol.Panorama, "Panorama", "全景 相机 拍照")
        icon(MiuixIcons.Symbol.PaperTexture, "Paper Texture", "纸张 纹理")
        icon(MiuixIcons.Symbol.PasteEditPoint, "Paste Edit Point", "粘贴 编辑")
        icon(MiuixIcons.Symbol.Pause, "Pause", "暂停")
        icon(MiuixIcons.Symbol.PauseFill, "暂停", "Pause Fill 播放控制 实心")
        icon(MiuixIcons.Symbol.PauseWithCircle, "圆形暂停", "Pause With Circle 暂停播放 圆圈")
        icon(MiuixIcons.Symbol.PauseWithCircleBottom, "圆形停止", "Pause With Circle Bottom 暂停 停止播放 圆圈 方块")
        icon(MiuixIcons.Symbol.PenPouch, "Pen Pouch", "笔袋 画笔 铅笔")
        icon(MiuixIcons.Symbol.Percentage, "百分号", "百分比 计算器 比例")
        icon(MiuixIcons.Symbol.PersonalIncomeTaxCalculator, "Personal Income Tax Calculator", "计算器 个人所得税 个税")
        icon(MiuixIcons.Symbol.Pet, "Pet", "宠物 爪印 猫狗")
        icon(MiuixIcons.Symbol.PhoneBackupRestore, "Phone Backup Restore", "电话 手机 备份 恢复数据")
        icon(MiuixIcons.Symbol.PhoneIcon, "Phone Icon", "电话 手机")
        icon(MiuixIcons.Symbol.PhoneLayout, "手机布局", "Phone Layout 手机 屏幕 排版")
        icon(MiuixIcons.Symbol.PhoneSeismometer, "手机地震仪", "Phone Seismometer 地震监测 手机测震 防震")
        icon(MiuixIcons.Symbol.PixelCleanup, "像素清理", "Pixel Cleanup 图片 画质 修复")
        icon(MiuixIcons.Symbol.Play, "Play", "播放")
        icon(MiuixIcons.Symbol.PlayFill, "实心播放", "Play Fill 视频 音乐 三角形 天气预报播放 Weather Forecast Play")
        icon(MiuixIcons.Symbol.PlaybackSpeed, "Playback Speed", "播放速度 倍速 快进")
        icon(MiuixIcons.Symbol.Playlist, "Playlist", "播放列表 歌单")
        icon(MiuixIcons.Symbol.Portal, "传送门", "入口 门户 圆环")
        icon(MiuixIcons.Symbol.Portrait, "Portrait", "人像 摄影 光圈")
        icon(MiuixIcons.Symbol.PowerSavingBattery, "省电电池", "Power Saving Battery 省电模式 节电 电量")
        icon(MiuixIcons.Symbol.Ppt, "Ppt", "演示文稿 幻灯片")
        icon(MiuixIcons.Symbol.PptNotes, "Ppt Notes", "笔记 幻灯片 备注")
        icon(MiuixIcons.Symbol.PresentPersonalMedicalIdCard, "出示急救卡", "Present Personal Medical Id Card 医疗急救卡 个人医疗信息")
        icon(MiuixIcons.Symbol.PreviousFill, "上一首", "Previous Fill 上一曲 上一段 切歌 实心")
        icon(MiuixIcons.Symbol.PreviousLine, "上一曲", "Previous Line 上一首 上一段 切歌 线框")
        icon(MiuixIcons.Symbol.Print, "Print", "打印 打印机")
        icon(MiuixIcons.Symbol.PrivacyLab, "隐私实验室", "Privacy Lab 隐私保护 试验 烧瓶")
        icon(MiuixIcons.Symbol.PrivacyProtectionWatermark, "Privacy Protection Watermark", "隐私 隐私保护水印")
        icon(MiuixIcons.Symbol.PrivacySecurity, "Privacy Security", "隐私 安全")
        icon(MiuixIcons.Symbol.Processor, "Processor", "处理器 芯片 CPU")
        icon(MiuixIcons.Symbol.Professional, "专业", "专业模式 眼镜")
        icon(MiuixIcons.Symbol.Profile, "Profile", "个人资料 头像 用户")
        icon(MiuixIcons.Symbol.Prohibit, "Prohibit", "禁止 禁用 拦截")
        icon(MiuixIcons.Symbol.ProhibitFill, "禁止", "Prohibit Fill 禁用 不允许 实心")
        icon(MiuixIcons.Symbol.Promotions, "Promotions", "推广 宣传 喇叭")
    }

    private fun MutableList<MiuixIconEntry>.addQToR() {
        icon(MiuixIcons.Symbol.QQ, "QQ", "腾讯 社交 聊天 企鹅")
        icon(MiuixIcons.Symbol.QrCode, "二维码", "Qr Code 扫码 扫一扫 条码")
        icon(MiuixIcons.Symbol.QuotationMarks, "Quotation Marks", "引号 引用")
        icon(MiuixIcons.Symbol.Rainstorm, "暴雨", "强降雨 下雨 天气 预警")
        icon(MiuixIcons.Symbol.Ram, "Ram", "内存 芯片 运存")
        icon(MiuixIcons.Symbol.Raw, "Raw", "原片 原始照片")
        icon(MiuixIcons.Symbol.Read, "Read", "已读 阅读 消息")
        icon(MiuixIcons.Symbol.RealEstateAgency, "Real Estate Agency", "房产 中介 经纪人")
        icon(MiuixIcons.Symbol.RearScreen, "Rear Screen", "屏幕 截屏 背屏 副屏")
        icon(MiuixIcons.Symbol.Recent, "Recent", "最近 历史记录 时钟")
        icon(MiuixIcons.Symbol.RecordingFill, "录音磁带", "Recording Fill 录音机 录制 实心")
        icon(MiuixIcons.Symbol.RecordingTape, "Recording Tape", "录音 录屏 磁带 录音机")
        icon(MiuixIcons.Symbol.RedPacketAssistant, "红包助手", "Red Packet Assistant 抢红包 红包提醒")
        icon(MiuixIcons.Symbol.Redo, "Redo", "重做 恢复")
        icon(MiuixIcons.Symbol.ReferenceFace, "参考人脸", "Reference Face 面部 表情 人像")
        icon(MiuixIcons.Symbol.ReferencePose, "参考姿势", "Reference Pose 拍照 人像 动作")
        icon(MiuixIcons.Symbol.Remove1, "Remove 1", "移除 删除 移出")
        icon(MiuixIcons.Symbol.Remove2, "Remove 2", "移除 删除 减号")
        icon(MiuixIcons.Symbol.RemoveContact, "Remove Contact", "删除联系人 移除")
        icon(MiuixIcons.Symbol.Rename, "Rename", "重命名 改名")
        icon(MiuixIcons.Symbol.Repair2, "Repair 2", "修复 维护")
        icon(MiuixIcons.Symbol.RepairMode, "Repair Mode", "修复 维护 维修模式")
        icon(MiuixIcons.Symbol.RepairPricing, "Repair Pricing", "修复 维护 维修价格")
        icon(MiuixIcons.Symbol.Replace, "Replace", "替换 切换 交换")
        icon(MiuixIcons.Symbol.Reply, "Reply", "回复 消息")
        icon(MiuixIcons.Symbol.ReplyAll, "Reply All", "全部回复 消息")
        icon(MiuixIcons.Symbol.Report, "Report", "举报 报告 盾牌 警告")
        icon(MiuixIcons.Symbol.ReportEarthquakeInfo, "上报震情", "Report Earthquake Info 地震信息 地震反馈 报告")
        icon(MiuixIcons.Symbol.ResetFill, "实心重置", "Reset Fill 还原 恢复 刷新")
        icon(MiuixIcons.Symbol.Resolution, "Resolution", "分辨率 画质 像素")
        icon(MiuixIcons.Symbol.Restricted0, "Restricted 0", "尾号限行 车牌 数字 0")
        icon(MiuixIcons.Symbol.Restricted1, "Restricted 1", "尾号限行 车牌 数字 1")
        icon(MiuixIcons.Symbol.Restricted16, "Restricted 16", "尾号限行 车牌 数字 1和6")
        icon(MiuixIcons.Symbol.Restricted2, "Restricted 2", "尾号限行 车牌 数字 2")
        icon(MiuixIcons.Symbol.Restricted27, "Restricted 27", "尾号限行 车牌 数字 2和7")
        icon(MiuixIcons.Symbol.Restricted3, "Restricted 3", "尾号限行 车牌 数字 3")
        icon(MiuixIcons.Symbol.Restricted38, "Restricted 38", "尾号限行 车牌 数字 3和8")
        icon(MiuixIcons.Symbol.Restricted4, "Restricted 4", "尾号限行 车牌 数字 4")
        icon(MiuixIcons.Symbol.Restricted49, "Restricted 49", "尾号限行 车牌 数字 4和9")
        icon(MiuixIcons.Symbol.Restricted5, "Restricted 5", "尾号限行 车牌 数字 5")
        icon(MiuixIcons.Symbol.Restricted50, "Restricted 50", "尾号限行 车牌 数字 5和0")
        icon(MiuixIcons.Symbol.Restricted6, "Restricted 6", "尾号限行 车牌 数字 6")
        icon(MiuixIcons.Symbol.Restricted7, "Restricted 7", "尾号限行 车牌 数字 7")
        icon(MiuixIcons.Symbol.Restricted8, "Restricted 8", "尾号限行 车牌 数字 8")
        icon(MiuixIcons.Symbol.Restricted9, "Restricted 9", "尾号限行 车牌 数字 9")
        icon(MiuixIcons.Symbol.ReverseCharging, "反向充电", "Reverse Charging 无线充电 反充 电源")
        icon(MiuixIcons.Symbol.Rewind, "快退", "后退15秒 倒退 播放 回放")
        icon(MiuixIcons.Symbol.RightAlign, "右对齐", "Right Align 靠右 文字 排版 段落")
        icon(MiuixIcons.Symbol.RightEarbud, "Right Earbud", "右耳机 右耳塞")
        icon(MiuixIcons.Symbol.RightSplitScreen1, "Right Split Screen 1", "分屏 屏幕 截屏")
        icon(MiuixIcons.Symbol.RightSplitScreen2, "Right Split Screen 2", "分屏 屏幕 截屏")
        icon(MiuixIcons.Symbol.RingtoneMuted, "Ringtone Muted", "铃声静音 关闭通知")
        icon(MiuixIcons.Symbol.RiskComplaint, "风险投诉", "Risk Complaint 举报 风险提示 盾牌")
        icon(MiuixIcons.Symbol.RoadIcing, "道路结冰", "Road Icing 冰冻 路滑 天气 预警")
        icon(MiuixIcons.Symbol.Roaming, "漫游", "数据漫游 移动网络 国际")
        icon(MiuixIcons.Symbol.RotateLeft, "Rotate Left", "向左旋转 左转 翻转")
    }

    private fun MutableList<MiuixIconEntry>.addS() {
        icon(MiuixIcons.Symbol.SU7UltraTrack, "赛道模式", "SU7 Ultra Track 小米汽车 赛车 赛道 旗帜")
        icon(MiuixIcons.Symbol.SafeSharing, "安全分享", "Safe Sharing 隐私保护 安全共享 转发")
        icon(MiuixIcons.Symbol.Sandstorm, "沙尘暴", "扬沙 风沙 天气 预警")
        icon(MiuixIcons.Symbol.SatelliteNetwork, "卫星网络", "Satellite Network 卫星通信 信号 连接")
        icon(MiuixIcons.Symbol.Save, "Save", "保存")
        icon(MiuixIcons.Symbol.ScheduleManagement, "Schedule Management", "日程 日程管理")
        icon(MiuixIcons.Symbol.ScheduledPowerOnOff, "定时开关机", "Scheduled Power On Off 开机 关机 电源 计划")
        icon(MiuixIcons.Symbol.ScreenCaptureRecording, "截屏录制", "Screen Capture Recording 截图 录屏 屏幕录制")
        icon(MiuixIcons.Symbol.ScreenFlickering, "屏幕闪烁", "Screen Flickering 闪屏 频闪 显示")
        icon(MiuixIcons.Symbol.ScreenProtectionActive, "屏幕保护", "Screen Protection Active 屏保 护盾 屏幕防护")
        icon(MiuixIcons.Symbol.ScreenRecognition, "屏幕识别", "Screen Recognition 识屏 智能识别 AI")
        icon(MiuixIcons.Symbol.ScreenSharingProtection, "共享屏幕保护", "Screen Sharing Protection 屏幕共享 投屏 隐私保护")
        icon(MiuixIcons.Symbol.ScreenSize, "Screen Size", "屏幕 截屏 屏幕尺寸")
        icon(MiuixIcons.Symbol.ScreenshotScreenRecording, "截图录屏", "Screenshot Screen Recording 截屏 屏幕录制 录像")
        icon(MiuixIcons.Symbol.SearchBoxClear, "Search Box Clear", "搜索 查找 清理 清空搜索框")
        icon(MiuixIcons.Symbol.SearchDevice, "Search Device", "搜索 查找 设备")
        icon(MiuixIcons.Symbol.SearchEnhancement, "增强搜索", "Search Enhancement 智能搜索 搜索增强 查找 放大镜")
        icon(MiuixIcons.Symbol.SecurityEmergency, "Security Emergency", "安全 紧急求助 警报")
        icon(MiuixIcons.Symbol.SecurityStatus, "Security Status", "安全 安全状态 盾牌")
        icon(MiuixIcons.Symbol.SelectAll, "Select All", "全选 全部选择")
        icon(MiuixIcons.Symbol.Selfie, "自拍", "前置相机 人像 拍照 Selfie Line 1")
        icon(MiuixIcons.Symbol.Send, "Send", "发送")
        icon(MiuixIcons.Symbol.SendActivation, "发送", "Send Activation 上箭头 激活 提交")
        icon(MiuixIcons.Symbol.Sensor, "传感器", "感应器 探测 报警")
        icon(MiuixIcons.Symbol.SharedAlbum, "共享相册", "Shared Album 分享照片 家庭相册")
        icon(MiuixIcons.Symbol.SharedMembers, "Shared Members", "共享成员 用户 群组")
        icon(MiuixIcons.Symbol.ShortVideo, "Short Video", "视频")
        icon(MiuixIcons.Symbol.Show, "Show", "显示 查看 眼睛")
        icon(MiuixIcons.Symbol.ShowSpeakerLabel, "Show Speaker Label", "扬声器 显示发言人标签")
        icon(MiuixIcons.Symbol.ShutdownPasswordVerification, "关机验证", "Shutdown Password Verification 关机密码 身份验证 钥匙")
        icon(MiuixIcons.Symbol.Sidebar, "Sidebar", "侧边栏 导航")
        icon(MiuixIcons.Symbol.SidebarCollapse, "Sidebar Collapse", "收起侧边栏 折叠")
        icon(MiuixIcons.Symbol.SidebarExpand, "Sidebar Expand", "展开侧边栏")
        icon(MiuixIcons.Symbol.Signal, "手机信号", "网络 信号强度 信号格")
        icon(MiuixIcons.Symbol.SimCardSecurityProtection, "SIM卡保护", "Sim Card Security Protection 手机卡 安全保护 防盗")
        icon(MiuixIcons.Symbol.SimilarFilter, "Similar Filter", "筛选 相似筛选")
        icon(MiuixIcons.Symbol.Sleep, "Sleep", "睡眠 休息 床")
        icon(MiuixIcons.Symbol.Slideshow, "Slideshow", "幻灯片 放映")
        icon(MiuixIcons.Symbol.SlowMotion, "Slow Motion", "慢动作 慢速")
        icon(MiuixIcons.Symbol.SmallPrecipitationOccurring, "小雨", "Small Precipitation Occurring 弱降水 降雨 水滴 天气")
        icon(MiuixIcons.Symbol.SmallWindowFold, "Small Window Fold", "小窗 窗口 折叠屏")
        icon(MiuixIcons.Symbol.SmallWindowPhone, "手机小窗", "Small Window Phone 小窗口 悬浮窗 分屏")
        icon(MiuixIcons.Symbol.SmartAgent, "智能体", "Smart Agent 智能助手 代理 对话 AI")
        icon(MiuixIcons.Symbol.SmartLockCategory, "智能门锁", "Smart Lock Category 智能锁 门禁 开锁")
        icon(MiuixIcons.Symbol.SmartMovie, "智能成片", "Smart Movie 电影 视频剪辑 自动剪辑 AI")
        icon(MiuixIcons.Symbol.SmartSpeakerWithScreen, "Smart Speaker With Screen", "扬声器 屏幕 截屏 智能音箱")
        icon(MiuixIcons.Symbol.Smile, "Smile", "笑脸 微笑 表情")
        icon(MiuixIcons.Symbol.Smog, "雾霾", "空气污染 天气 预警")
        icon(MiuixIcons.Symbol.SmokeSensorCategory, "烟雾传感器", "Smoke Sensor Category 烟感 火灾报警器 烟雾报警")
        icon(MiuixIcons.Symbol.SnowSnowing, "降雪", "Snow Snowing 下雪 雪花 天气")
        icon(MiuixIcons.Symbol.Sort2, "Sort 2", "排序")
        icon(MiuixIcons.Symbol.Sos, "紧急求助", "紧急呼救 救援 报警")
        icon(MiuixIcons.Symbol.Sound, "声音", "语音 麦克风 话筒")
        icon(MiuixIcons.Symbol.SoundVibration, "Sound Vibration", "声音 振动 震动")
        icon(MiuixIcons.Symbol.SoundWave, "Sound Wave", "声音 声波 波形")
        icon(MiuixIcons.Symbol.Spam, "垃圾信息", "垃圾短信 骚扰 删除 垃圾桶")
        icon(MiuixIcons.Symbol.SpeedConversion, "Speed Conversion", "速度换算 单位转换")
        icon(MiuixIcons.Symbol.SpeedPlayback0Point5x, "Speed Playback 0 Point 5", "播放速度 半速 0.5倍速")
        icon(MiuixIcons.Symbol.SpeedPlayback1x, "Speed Playback 1", "播放速度 原速 1倍速")
        icon(MiuixIcons.Symbol.Sports, "运动", "步行 走路 健身")
        icon(MiuixIcons.Symbol.StandardCharging, "普通充电", "Standard Charging 标准充电 电源 闪电")
        icon(MiuixIcons.Symbol.Start, "Start", "开始 播放")
        icon(MiuixIcons.Symbol.StartFill, "开始播放", "Start Fill 开始 实心 圆形 三角形")
        icon(MiuixIcons.Symbol.Steps, "Steps", "步数 计步 脚印 运动")
        icon(MiuixIcons.Symbol.StereoSpeaker, "Stereo Speaker", "扬声器 立体声 音箱")
        icon(MiuixIcons.Symbol.Sticker, "贴纸", "标签 图片装饰 表情")
        icon(MiuixIcons.Symbol.Stitching, "拼接", "拼图 拼贴 图片合成")
        icon(MiuixIcons.Symbol.Stop, "停止", "结束 播放 方块")
        icon(MiuixIcons.Symbol.Strikethrough, "删除线", "划线 文字 格式")
        icon(MiuixIcons.Symbol.Structure, "结构", "立方体 方块 三维")
        icon(MiuixIcons.Symbol.Stylus, "Stylus", "手写笔 触控笔 铅笔")
        icon(MiuixIcons.Symbol.SubnetMask, "Subnet Mask", "子网掩码 网络")
        icon(MiuixIcons.Symbol.SubtitleTranscription, "字幕转写", "Subtitle Transcription 语音转文字 字幕识别 转录")
        icon(MiuixIcons.Symbol.Subtract, "减号", "减法 减少 计算器")
        icon(MiuixIcons.Symbol.SubtractSetCircleBottom, "Subtract Set Circle Bottom", "减号 减少 删除")
        icon(MiuixIcons.Symbol.SuitableForCarWash, "Suitable For Car Wash", "汽车 出行 适宜洗车 天气")
        icon(MiuixIcons.Symbol.SuitableForHeavyJacket, "Suitable For Heavy Jacket", "厚外套 穿衣 天气")
        icon(MiuixIcons.Symbol.SuitableForLightJacket, "Suitable For Light Jacket", "薄外套 穿衣 天气")
        icon(MiuixIcons.Symbol.SuitableForLongSleeves, "Suitable For Long Sleeves", "长袖 穿衣 天气")
        icon(MiuixIcons.Symbol.SuitableForShortSleeves, "Suitable For Short Sleeves", "短袖 穿衣 天气")
        icon(MiuixIcons.Symbol.SuitableForWindbreaker, "Suitable For Windbreaker", "风衣 穿衣 天气")
        icon(MiuixIcons.Symbol.SunProtectionAdvised, "Sun Protection Advised", "建议防晒 太阳 天气")
        icon(MiuixIcons.Symbol.SuperXiaoaiMuted, "Super Xiaoai Muted", "超级小爱 静音")
        icon(MiuixIcons.Symbol.Surround, "Surround", "环绕声 音效")
        icon(MiuixIcons.Symbol.SwapSmallWindows, "Swap Small Windows", "小窗 交换小窗 切换")
        icon(MiuixIcons.Symbol.Switch, "切换", "开关 交换 上下箭头")
        icon(MiuixIcons.Symbol.SwitchBackground, "切换背景", "Switch Background 更换背景 图片 替换")
        icon(MiuixIcons.Symbol.SwitchCamera, "切换相机", "Switch Camera 翻转镜头 摄像头 前后切换")
        icon(MiuixIcons.Symbol.SystemClone, "系统分身", "System Clone 手机分身 克隆 双系统")
        icon(MiuixIcons.Symbol.SystemPersonalization, "System Personalization", "系统个性化 主题 刷子")
        icon(MiuixIcons.Symbol.SystemUpdate, "System Update", "系统更新 升级")
    }

    private fun MutableList<MiuixIconEntry>.addTToZ() {
        icon(MiuixIcons.Symbol.Tags, "Tags", "标签")
        icon(MiuixIcons.Symbol.TakePhoto, "Take Photo", "照片 拍照 相机")
        icon(MiuixIcons.Symbol.Talkback, "Talkback", "屏幕朗读 无障碍 读屏")
        icon(MiuixIcons.Symbol.TaskManager, "任务管理", "Task Manager 管理器 后台 进程 性能监控")
        icon(MiuixIcons.Symbol.Taxi, "出租车", "打车 的士 出行")
        icon(MiuixIcons.Symbol.TelecomFraudProtection, "电诈防护", "Telecom Fraud Protection 电信诈骗 反诈 安全保护")
        icon(MiuixIcons.Symbol.TemperatureConversion, "Temperature Conversion", "温度换算 单位转换")
        icon(MiuixIcons.Symbol.TextExtraction, "提取文字", "Text Extraction 文字识别 图片转文字 文本提取 OCR")
        icon(MiuixIcons.Symbol.TextInput, "文字输入", "Text Input 文本编辑 输入法 手写")
        icon(MiuixIcons.Symbol.Th1, "Th 1", "日历 日期 1号 1日")
        icon(MiuixIcons.Symbol.Th10, "Th 10", "日历 日期 10号 10日")
        icon(MiuixIcons.Symbol.Th11, "Th 11", "日历 日期 11号 11日")
        icon(MiuixIcons.Symbol.Th12, "Th 12", "日历 日期 12号 12日")
        icon(MiuixIcons.Symbol.Th13, "Th 13", "日历 日期 13号 13日")
        icon(MiuixIcons.Symbol.Th14, "Th 14", "日历 日期 14号 14日")
        icon(MiuixIcons.Symbol.Th15, "Th 15", "日历 日期 15号 15日")
        icon(MiuixIcons.Symbol.Th16, "Th 16", "日历 日期 16号 16日")
        icon(MiuixIcons.Symbol.Th17, "Th 17", "日历 日期 17号 17日")
        icon(MiuixIcons.Symbol.Th18, "Th 18", "日历 日期 18号 18日")
        icon(MiuixIcons.Symbol.Th19, "Th 19", "日历 日期 19号 19日")
        icon(MiuixIcons.Symbol.Th2, "Th 2", "日历 日期 2号 2日")
        icon(MiuixIcons.Symbol.Th20, "Th 20", "日历 日期 20号 20日")
        icon(MiuixIcons.Symbol.Th21, "Th 21", "日历 日期 21号 21日")
        icon(MiuixIcons.Symbol.Th22, "Th 22", "日历 日期 22号 22日")
        icon(MiuixIcons.Symbol.Th23, "Th 23", "日历 日期 23号 23日")
        icon(MiuixIcons.Symbol.Th24, "Th 24", "日历 日期 24号 24日")
        icon(MiuixIcons.Symbol.Th25, "Th 25", "日历 日期 25号 25日")
        icon(MiuixIcons.Symbol.Th26, "Th 26", "日历 日期 26号 26日")
        icon(MiuixIcons.Symbol.Th27, "Th 27", "日历 日期 27号 27日")
        icon(MiuixIcons.Symbol.Th28, "Th 28", "日历 日期 28号 28日")
        icon(MiuixIcons.Symbol.Th29, "Th 29", "日历 日期 29号 29日")
        icon(MiuixIcons.Symbol.Th3, "Th 3", "日历 日期 3号 3日")
        icon(MiuixIcons.Symbol.Th30, "Th 30", "日历 日期 30号 30日")
        icon(MiuixIcons.Symbol.Th31, "Th 31", "日历 日期 31号 31日")
        icon(MiuixIcons.Symbol.Th4, "Th 4", "日历 日期 4号 4日")
        icon(MiuixIcons.Symbol.Th5, "Th 5", "日历 日期 5号 5日")
        icon(MiuixIcons.Symbol.Th6, "Th 6", "日历 日期 6号 6日")
        icon(MiuixIcons.Symbol.Th7, "Th 7", "日历 日期 7号 7日")
        icon(MiuixIcons.Symbol.Th8, "Th 8", "日历 日期 8号 8日")
        icon(MiuixIcons.Symbol.Th9, "Th 9", "日历 日期 9号 9日")
        icon(MiuixIcons.Symbol.ThemeCategories, "Theme Categories", "主题 主题分类")
        icon(MiuixIcons.Symbol.ThirdPartyAppsData, "Third Party Apps Data", "第三方应用数据")
        icon(MiuixIcons.Symbol.Thumbnail, "Thumbnail", "缩略图 预览")
        icon(MiuixIcons.Symbol.ThunderAndLightning, "雷电", "Thunder And Lightning 闪电 打雷 雷雨 天气")
        icon(MiuixIcons.Symbol.TimeLapse, "Time Lapse", "延时摄影 缩时 拍照")
        icon(MiuixIcons.Symbol.ToDo, "待办事项", "To Do 任务 清单 勾选 完成")
        icon(MiuixIcons.Symbol.ToggleControlShortcut, "Toggle Control Shortcut", "控制 快捷开关")
        icon(MiuixIcons.Symbol.Toolbox, "工具箱", "工具盒 工具包")
        icon(MiuixIcons.Symbol.TopDownloads, "Top Downloads", "下载排行 榜单 奖杯")
        icon(MiuixIcons.Symbol.TopNavigation, "Top Navigation", "顶部导航")
        icon(MiuixIcons.Symbol.TopSplitScreen1, "Top Split Screen 1", "分屏 屏幕 截屏")
        icon(MiuixIcons.Symbol.TopSplitScreen2, "Top Split Screen 2", "分屏 屏幕 截屏")
        icon(MiuixIcons.Symbol.TouchHaptics, "触感反馈", "Touch Haptics 触摸 触觉 振动 震动 点击")
        icon(MiuixIcons.Symbol.TransparencyMode, "通透模式", "Transparency Mode 环境声 耳机 透明模式")
        icon(MiuixIcons.Symbol.Trim, "Trim", "修剪 裁剪 剪刀")
        icon(MiuixIcons.Symbol.Tty, "文字电话", "文本电话 听障 无障碍")
        icon(MiuixIcons.Symbol.TvSoundbar, "Tv Soundbar", "电视 回音壁 音响")
        icon(MiuixIcons.Symbol.TvStereo, "Tv Stereo", "电视 立体声 音响")
        icon(MiuixIcons.Symbol.Typhoon, "台风", "风暴 飓风 天气 预警")
        icon(MiuixIcons.Symbol.UmbrellaNeeded, "Umbrella Needed", "需要带伞 雨伞 下雨 天气")
        icon(MiuixIcons.Symbol.UmbrellaNotNeeded, "Umbrella Not Needed", "无需带伞 雨伞 天气")
        icon(MiuixIcons.Symbol.Underline, "Underline", "下划线 文字")
        icon(MiuixIcons.Symbol.Undo, "Undo", "撤销 撤回 返回")
        icon(MiuixIcons.Symbol.Universal, "通用", "常规 默认")
        icon(MiuixIcons.Symbol.UnorderedList, "无序列表", "Unordered List 项目符号 排版 列表")
        icon(MiuixIcons.Symbol.Unpin, "Unpin", "取消置顶 图钉")
        icon(MiuixIcons.Symbol.Unstar, "Unstar", "取消收藏 星星")
        icon(MiuixIcons.Symbol.Up, "向上", "上箭头 向上箭头 上升")
        icon(MiuixIcons.Symbol.Update, "Update", "更新 升级")
        icon(MiuixIcons.Symbol.UppercaseNumerals, "Uppercase Numerals", "大写数字 金额")
        icon(MiuixIcons.Symbol.UsageExperienceEvaluation, "Usage Experience Evaluation", "使用体验 评价 反馈")
        icon(MiuixIcons.Symbol.UsageHelp, "Usage Help", "帮助 使用帮助")
        icon(MiuixIcons.Symbol.UsbDrive, "U盘", "Usb Drive 移动存储 闪存盘 USB设备")
        icon(MiuixIcons.Symbol.UsbDriveBackupRestore, "Usb Drive Backup Restore", "usb 调试 备份 U盘 恢复")
        icon(MiuixIcons.Symbol.VerticalSplit, "Vertical Split", "分屏")
        icon(MiuixIcons.Symbol.VerySusceptibleToCold, "Very Susceptible To Cold", "易感冒 药品 天气")
        icon(MiuixIcons.Symbol.Vibration, "振动", "震动 振动模式 手机")
        icon(MiuixIcons.Symbol.VibrationOff, "关闭振动", "Vibration Off 关闭震动 禁用振动 静音")
        icon(MiuixIcons.Symbol.VideoEffects, "视频特效", "Video Effects 影片效果 滤镜")
        icon(MiuixIcons.Symbol.VideoSpecialCleanup, "视频清理", "Video Special Cleanup 专项清理 视频文件 存储")
        icon(MiuixIcons.Symbol.Videography, "Videography", "摄像 录像 视频")
        icon(MiuixIcons.Symbol.View, "视图", "查看 视角 三维 坐标轴")
        icon(MiuixIcons.Symbol.ViewInDocumentViewer, "View In Document Viewer", "文档 查看文档")
        icon(MiuixIcons.Symbol.ViewWatchOnWrist, "View Watch On Wrist", "手表 腕表 佩戴")
        icon(MiuixIcons.Symbol.VirusScan, "病毒扫描", "Virus Scan 病毒查杀 杀毒 安全检测")
        icon(MiuixIcons.Symbol.Vlog, "Vlog", "视频博客 生活记录")
        icon(MiuixIcons.Symbol.VoWifi, "无线通话", "Vo Wifi 无线网络 电话 Wi-Fi通话 网络电话")
        icon(MiuixIcons.Symbol.VoWifi1, "卡1无线通话", "Vo Wifi 1 无线网络 电话 Wi-Fi通话 SIM卡1")
        icon(MiuixIcons.Symbol.VoWifi2, "卡2无线通话", "Vo Wifi 2 无线网络 电话 Wi-Fi通话 SIM卡2")
        icon(MiuixIcons.Symbol.Volte, "高清语音", "高清通话 电话 移动网络")
        icon(MiuixIcons.Symbol.VolteNoService, "通话无服务", "Volte No Service 高清通话 无信号 电话")
        icon(MiuixIcons.Symbol.VolumeConversion, "Volume Conversion", "音量 体积换算 容积 单位转换")
        icon(MiuixIcons.Symbol.VolumeHigh, "高音量", "Volume High 大音量 声音 扬声器 喇叭")
        icon(MiuixIcons.Symbol.VolumeLow, "低音量", "Volume Low 小音量 声音 扬声器 喇叭")
        icon(MiuixIcons.Symbol.Vpn, "VPN 标识", "代理 虚拟专用网络 网络连接")
        icon(MiuixIcons.Symbol.Vr, "Vr", "虚拟现实 眼镜")
        icon(MiuixIcons.Symbol.Waiting, "Waiting", "等待 时钟 时间")
        icon(MiuixIcons.Symbol.WatchingVideo, "观看视频", "Watching Video 看视频 播放 影片")
        icon(MiuixIcons.Symbol.WaterLeakSensorCategory, "水浸传感器", "Water Leak Sensor Category 漏水检测 水滴 报警器")
        icon(MiuixIcons.Symbol.WearableUniversal, "Wearable Universal", "穿戴设备 手环")
        icon(MiuixIcons.Symbol.WebProtection, "网页防护", "Web Protection 浏览器 上网保护 网络安全 盾牌")
        icon(MiuixIcons.Symbol.Webcam, "Webcam", "摄像头 网络摄像机")
        icon(MiuixIcons.Symbol.Weeks, "Weeks", "星期 周 日历")
        icon(MiuixIcons.Symbol.WeightConversion, "Weight Conversion", "重量换算 单位转换")
        icon(MiuixIcons.Symbol.Whatsapp, "WhatsApp", "即时通讯 社交 聊天 电话")
        icon(MiuixIcons.Symbol.WholeHouseAudio, "Whole House Audio", "音频 全屋音响")
        icon(MiuixIcons.Symbol.WiFiAnomaly, "无线异常", "Wi Fi Anomaly Wi-Fi异常 无线网络 连接故障 感叹号")
        icon(MiuixIcons.Symbol.WiredEarphones, "有线耳机", "Wired Earphones 耳塞 音频")
        icon(MiuixIcons.Symbol.WiredHdmi, "Wired Hdmi", "有线连接 高清接口")
        icon(MiuixIcons.Symbol.WlanTechnicalStandard, "Wlan Technical Standard", "wifi 无线 网络 无线标准")
        icon(MiuixIcons.Symbol.Woman, "女性", "女人 女士 人物")
        icon(MiuixIcons.Symbol.WorldClock, "World Clock", "世界时钟 时区")
        icon(MiuixIcons.Symbol.Xiaoai, "小爱同学", "小米 小爱 语音助手 智能助理")
        icon(MiuixIcons.Symbol.XiaoaiMemory, "小爱记忆", "Xiaoai Memory 小爱同学 智能助手 记忆管理")
        icon(MiuixIcons.Symbol.XiaomiCard, "Xiaomi Card", "小米 卡片")
        icon(MiuixIcons.Symbol.XiaomiCommunity, "小米社区", "Xiaomi Community 米粉 论坛 社区")
        icon(MiuixIcons.Symbol.XiaomiListen, "Xiaomi Listen", "小米 小米听见")
        icon(MiuixIcons.Symbol.XiaomiOneFingerLink, "Xiaomi One Finger Link", "小米 链接 一指连")
        icon(MiuixIcons.Symbol.XiaomiSmartBand, "Xiaomi Smart Band", "小米 小米手环 智能穿戴")
        icon(MiuixIcons.Symbol.XiaomiWatchRound, "Xiaomi Watch Round", "小米 手表 圆形手表")
        icon(MiuixIcons.Symbol.XiaomiWatchSquare, "Xiaomi Watch Square", "小米 手表 方形手表")
        icon(MiuixIcons.Symbol.Years, "Years", "年份 日历")
        icon(MiuixIcons.Symbol.ZoomInFullScreen, "全屏放大", "Zoom In Full Screen 最大化 缩放 窗口")
        icon(MiuixIcons.Symbol.ZoomOut, "Zoom Out", "缩放 缩小")
        icon(MiuixIcons.Symbol.ZoomOutWindow, "缩小窗口", "Zoom Out Window 退出全屏 缩放 还原窗口")
        icon(MiuixIcons.Symbol.ZoomRing, "Zoom Ring", "缩放 变焦环")
    }
}
