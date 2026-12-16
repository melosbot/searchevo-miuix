package com.searchevo.miuix.ui.components

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AccessControl
import top.yukonga.miuix.kmp.icon.symbol.AccountsSync
import top.yukonga.miuix.kmp.icon.symbol.Activity
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.AddBookmark
import top.yukonga.miuix.kmp.icon.symbol.AddCircle
import top.yukonga.miuix.kmp.icon.symbol.AddFolder
import top.yukonga.miuix.kmp.icon.symbol.AddMarker
import top.yukonga.miuix.kmp.icon.symbol.AddSetCircleBottom
import top.yukonga.miuix.kmp.icon.symbol.AddWindow
import top.yukonga.miuix.kmp.icon.symbol.Address
import top.yukonga.miuix.kmp.icon.symbol.AfterSalesPolicy
import top.yukonga.miuix.kmp.icon.symbol.Ai
import top.yukonga.miuix.kmp.icon.symbol.AiCall
import top.yukonga.miuix.kmp.icon.symbol.AiScan
import top.yukonga.miuix.kmp.icon.symbol.AiWriting
import top.yukonga.miuix.kmp.icon.symbol.Alarm
import top.yukonga.miuix.kmp.icon.symbol.AlarmMuted
import top.yukonga.miuix.kmp.icon.symbol.Album1
import top.yukonga.miuix.kmp.icon.symbol.Album2
import top.yukonga.miuix.kmp.icon.symbol.All
import top.yukonga.miuix.kmp.icon.symbol.AllSdCardData
import top.yukonga.miuix.kmp.icon.symbol.Annotation
import top.yukonga.miuix.kmp.icon.symbol.AnnotationSettings
import top.yukonga.miuix.kmp.icon.symbol.Answer
import top.yukonga.miuix.kmp.icon.symbol.AppData
import top.yukonga.miuix.kmp.icon.symbol.AppRecording
import top.yukonga.miuix.kmp.icon.symbol.AppSettings
import top.yukonga.miuix.kmp.icon.symbol.AreaConversion
import top.yukonga.miuix.kmp.icon.symbol.ArrowDown
import top.yukonga.miuix.kmp.icon.symbol.Audio
import top.yukonga.miuix.kmp.icon.symbol.AuthenticityCheck
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Background
import top.yukonga.miuix.kmp.icon.symbol.Backup
import top.yukonga.miuix.kmp.icon.symbol.BackupData
import top.yukonga.miuix.kmp.icon.symbol.BankCard
import top.yukonga.miuix.kmp.icon.symbol.BankCards
import top.yukonga.miuix.kmp.icon.symbol.Battery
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
import top.yukonga.miuix.kmp.icon.symbol.BeastMode
import top.yukonga.miuix.kmp.icon.symbol.Blacklist
import top.yukonga.miuix.kmp.icon.symbol.BlinkingPrompt
import top.yukonga.miuix.kmp.icon.symbol.Blocklist
import top.yukonga.miuix.kmp.icon.symbol.Bluetooth
import top.yukonga.miuix.kmp.icon.symbol.BluetoothHeadphones
import top.yukonga.miuix.kmp.icon.symbol.BluetoothMediaDevice
import top.yukonga.miuix.kmp.icon.symbol.BmiCalculator
import top.yukonga.miuix.kmp.icon.symbol.Book
import top.yukonga.miuix.kmp.icon.symbol.BookCourseSchedule
import top.yukonga.miuix.kmp.icon.symbol.Bookmark
import top.yukonga.miuix.kmp.icon.symbol.BookmarkSelected
import top.yukonga.miuix.kmp.icon.symbol.Bookmarked
import top.yukonga.miuix.kmp.icon.symbol.BorderlessCanvas
import top.yukonga.miuix.kmp.icon.symbol.BottomSplitScreen1
import top.yukonga.miuix.kmp.icon.symbol.BottomSplitScreen2
import top.yukonga.miuix.kmp.icon.symbol.BurstShot
import top.yukonga.miuix.kmp.icon.symbol.Calculator
import top.yukonga.miuix.kmp.icon.symbol.CallOutMenu
import top.yukonga.miuix.kmp.icon.symbol.CallRecording
import top.yukonga.miuix.kmp.icon.symbol.Calories
import top.yukonga.miuix.kmp.icon.symbol.Camera1
import top.yukonga.miuix.kmp.icon.symbol.Camera2
import top.yukonga.miuix.kmp.icon.symbol.CameraPhone
import top.yukonga.miuix.kmp.icon.symbol.Car
import top.yukonga.miuix.kmp.icon.symbol.Card12
import top.yukonga.miuix.kmp.icon.symbol.Card1SelectedPlus
import top.yukonga.miuix.kmp.icon.symbol.Card22
import top.yukonga.miuix.kmp.icon.symbol.Card2SelectedPlus
import top.yukonga.miuix.kmp.icon.symbol.Carrier
import top.yukonga.miuix.kmp.icon.symbol.ChargingCase
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Child
import top.yukonga.miuix.kmp.icon.symbol.ChildSafetyMode
import top.yukonga.miuix.kmp.icon.symbol.CinematicEffect
import top.yukonga.miuix.kmp.icon.symbol.Clear
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Close2
import top.yukonga.miuix.kmp.icon.symbol.Close3
import top.yukonga.miuix.kmp.icon.symbol.CloseSetCircleBottom
import top.yukonga.miuix.kmp.icon.symbol.CloudFill
import top.yukonga.miuix.kmp.icon.symbol.CollapseList
import top.yukonga.miuix.kmp.icon.symbol.Community
import top.yukonga.miuix.kmp.icon.symbol.Compass
import top.yukonga.miuix.kmp.icon.symbol.Compress
import top.yukonga.miuix.kmp.icon.symbol.Computer
import top.yukonga.miuix.kmp.icon.symbol.ComputerBackupRestore
import top.yukonga.miuix.kmp.icon.symbol.ConnectionSpeed
import top.yukonga.miuix.kmp.icon.symbol.Contacts
import top.yukonga.miuix.kmp.icon.symbol.ContactsBook
import top.yukonga.miuix.kmp.icon.symbol.ContactsCircle
import top.yukonga.miuix.kmp.icon.symbol.ControlCenter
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
import top.yukonga.miuix.kmp.icon.symbol.DailySelection
import top.yukonga.miuix.kmp.icon.symbol.Data
import top.yukonga.miuix.kmp.icon.symbol.Date
import top.yukonga.miuix.kmp.icon.symbol.DecorationMaintenance
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.DeletedApps
import top.yukonga.miuix.kmp.icon.symbol.Desktop
import top.yukonga.miuix.kmp.icon.symbol.Device
import top.yukonga.miuix.kmp.icon.symbol.Dialer
import top.yukonga.miuix.kmp.icon.symbol.DigitalStatistics
import top.yukonga.miuix.kmp.icon.symbol.Discount
import top.yukonga.miuix.kmp.icon.symbol.DislikeSelected
import top.yukonga.miuix.kmp.icon.symbol.DisplayBrightness
import top.yukonga.miuix.kmp.icon.symbol.Document
import top.yukonga.miuix.kmp.icon.symbol.DoodlePen
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.DrawerListHandle
import top.yukonga.miuix.kmp.icon.symbol.ECard
import top.yukonga.miuix.kmp.icon.symbol.Earphones
import top.yukonga.miuix.kmp.icon.symbol.EarphonesDisabled
import top.yukonga.miuix.kmp.icon.symbol.EarphonesWithMicrophone
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.EditSelection
import top.yukonga.miuix.kmp.icon.symbol.EditSubtitle
import top.yukonga.miuix.kmp.icon.symbol.EducationTraining
import top.yukonga.miuix.kmp.icon.symbol.Email
import top.yukonga.miuix.kmp.icon.symbol.Error1
import top.yukonga.miuix.kmp.icon.symbol.Error2
import top.yukonga.miuix.kmp.icon.symbol.ErrorCorrection
import top.yukonga.miuix.kmp.icon.symbol.EvenNumberLicensePlateRestriction
import top.yukonga.miuix.kmp.icon.symbol.ExpandLess
import top.yukonga.miuix.kmp.icon.symbol.ExpandList
import top.yukonga.miuix.kmp.icon.symbol.ExpandMore1
import top.yukonga.miuix.kmp.icon.symbol.ExpandMore2
import top.yukonga.miuix.kmp.icon.symbol.ExpandSetCircleBottom
import top.yukonga.miuix.kmp.icon.symbol.ExpressDeliveryTakeout
import top.yukonga.miuix.kmp.icon.symbol.Extract
import top.yukonga.miuix.kmp.icon.symbol.EyeProtection
import top.yukonga.miuix.kmp.icon.symbol.Face
import top.yukonga.miuix.kmp.icon.symbol.Favorites
import top.yukonga.miuix.kmp.icon.symbol.FavoritesFill
import top.yukonga.miuix.kmp.icon.symbol.Feedback1
import top.yukonga.miuix.kmp.icon.symbol.Feedback2
import top.yukonga.miuix.kmp.icon.symbol.File
import top.yukonga.miuix.kmp.icon.symbol.FileDownloads
import top.yukonga.miuix.kmp.icon.symbol.Filter
import top.yukonga.miuix.kmp.icon.symbol.Financial
import top.yukonga.miuix.kmp.icon.symbol.FingerprintFacePassword
import top.yukonga.miuix.kmp.icon.symbol.FitToScreen
import top.yukonga.miuix.kmp.icon.symbol.Flashlight
import top.yukonga.miuix.kmp.icon.symbol.FlipPhone
import top.yukonga.miuix.kmp.icon.symbol.FlipRight
import top.yukonga.miuix.kmp.icon.symbol.Folder
import top.yukonga.miuix.kmp.icon.symbol.FolderFill
import top.yukonga.miuix.kmp.icon.symbol.FoldingScreenMyDevice
import top.yukonga.miuix.kmp.icon.symbol.Forward
import top.yukonga.miuix.kmp.icon.symbol.FreezePanes
import top.yukonga.miuix.kmp.icon.symbol.FrequentlyUsed
import top.yukonga.miuix.kmp.icon.symbol.FullScreen
import top.yukonga.miuix.kmp.icon.symbol.GameConsole
import top.yukonga.miuix.kmp.icon.symbol.GeneratePdf
import top.yukonga.miuix.kmp.icon.symbol.GesturePassword
import top.yukonga.miuix.kmp.icon.symbol.Gif
import top.yukonga.miuix.kmp.icon.symbol.Gift
import top.yukonga.miuix.kmp.icon.symbol.Glasses
import top.yukonga.miuix.kmp.icon.symbol.GlobalVpn
import top.yukonga.miuix.kmp.icon.symbol.Google
import top.yukonga.miuix.kmp.icon.symbol.GoogleLens
import top.yukonga.miuix.kmp.icon.symbol.GridView
import top.yukonga.miuix.kmp.icon.symbol.HandwritingCalculator
import top.yukonga.miuix.kmp.icon.symbol.HangUp
import top.yukonga.miuix.kmp.icon.symbol.HapticIntensity
import top.yukonga.miuix.kmp.icon.symbol.Hd
import top.yukonga.miuix.kmp.icon.symbol.HealthyPhoneUsage
import top.yukonga.miuix.kmp.icon.symbol.HearingAid
import top.yukonga.miuix.kmp.icon.symbol.Help
import top.yukonga.miuix.kmp.icon.symbol.Hide
import top.yukonga.miuix.kmp.icon.symbol.HideSpeakerLabel
import top.yukonga.miuix.kmp.icon.symbol.HighRiskCall
import top.yukonga.miuix.kmp.icon.symbol.HighlighterPen
import top.yukonga.miuix.kmp.icon.symbol.HomeButton
import top.yukonga.miuix.kmp.icon.symbol.HomeScreen
import top.yukonga.miuix.kmp.icon.symbol.HorizontalSplit
import top.yukonga.miuix.kmp.icon.symbol.Hotspot
import top.yukonga.miuix.kmp.icon.symbol.HtmlViewer
import top.yukonga.miuix.kmp.icon.symbol.HybridPasswordWithFrame
import top.yukonga.miuix.kmp.icon.symbol.IcMultiSplitScreen
import top.yukonga.miuix.kmp.icon.symbol.IcReference
import top.yukonga.miuix.kmp.icon.symbol.IcSmallWindow
import top.yukonga.miuix.kmp.icon.symbol.IcSmallWindowLandscape
import top.yukonga.miuix.kmp.icon.symbol.IcSplitScreenHorizontal
import top.yukonga.miuix.kmp.icon.symbol.IcSplitScreenVertical
import top.yukonga.miuix.kmp.icon.symbol.IdCard
import top.yukonga.miuix.kmp.icon.symbol.Image
import top.yukonga.miuix.kmp.icon.symbol.Import
import top.yukonga.miuix.kmp.icon.symbol.IndoorSports
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Install
import top.yukonga.miuix.kmp.icon.symbol.InsufficientCloudStorageSpace
import top.yukonga.miuix.kmp.icon.symbol.InsuranceFinance
import top.yukonga.miuix.kmp.icon.symbol.IpAddress
import top.yukonga.miuix.kmp.icon.symbol.Iphone
import top.yukonga.miuix.kmp.icon.symbol.Item
import top.yukonga.miuix.kmp.icon.symbol.JumpNext
import top.yukonga.miuix.kmp.icon.symbol.JumpPrevious
import top.yukonga.miuix.kmp.icon.symbol.JumpToRecording
import top.yukonga.miuix.kmp.icon.symbol.Key
import top.yukonga.miuix.kmp.icon.symbol.Keyboard
import top.yukonga.miuix.kmp.icon.symbol.KeyboardMouseSharing
import top.yukonga.miuix.kmp.icon.symbol.KeyboardStylus
import top.yukonga.miuix.kmp.icon.symbol.LargeScreenZone
import top.yukonga.miuix.kmp.icon.symbol.Layers
import top.yukonga.miuix.kmp.icon.symbol.LeftEarbud
import top.yukonga.miuix.kmp.icon.symbol.LeftSplitScreen1
import top.yukonga.miuix.kmp.icon.symbol.LeftSplitScreen2
import top.yukonga.miuix.kmp.icon.symbol.LeicaMoment
import top.yukonga.miuix.kmp.icon.symbol.LengthConversion
import top.yukonga.miuix.kmp.icon.symbol.Level
import top.yukonga.miuix.kmp.icon.symbol.LikeSelected
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.ListView
import top.yukonga.miuix.kmp.icon.symbol.LoanPromotion
import top.yukonga.miuix.kmp.icon.symbol.Location
import top.yukonga.miuix.kmp.icon.symbol.Lock
import top.yukonga.miuix.kmp.icon.symbol.LockScreen
import top.yukonga.miuix.kmp.icon.symbol.Log1
import top.yukonga.miuix.kmp.icon.symbol.Log2
import top.yukonga.miuix.kmp.icon.symbol.MagicClone
import top.yukonga.miuix.kmp.icon.symbol.Maintenance
import top.yukonga.miuix.kmp.icon.symbol.MapAlbum
import top.yukonga.miuix.kmp.icon.symbol.MarkAllAsRead
import top.yukonga.miuix.kmp.icon.symbol.MarkAsRead
import top.yukonga.miuix.kmp.icon.symbol.MarkAsUnread
import top.yukonga.miuix.kmp.icon.symbol.MediaMuted
import top.yukonga.miuix.kmp.icon.symbol.MemoryFunction
import top.yukonga.miuix.kmp.icon.symbol.Menu
import top.yukonga.miuix.kmp.icon.symbol.Merge
import top.yukonga.miuix.kmp.icon.symbol.Messages
import top.yukonga.miuix.kmp.icon.symbol.MiHome
import top.yukonga.miuix.kmp.icon.symbol.Mic
import top.yukonga.miuix.kmp.icon.symbol.MicSlash
import top.yukonga.miuix.kmp.icon.symbol.Microphone
import top.yukonga.miuix.kmp.icon.symbol.MindMap
import top.yukonga.miuix.kmp.icon.symbol.MiniDrama
import top.yukonga.miuix.kmp.icon.symbol.MobileNetwork
import top.yukonga.miuix.kmp.icon.symbol.Moments
import top.yukonga.miuix.kmp.icon.symbol.Months
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.MoreCircle
import top.yukonga.miuix.kmp.icon.symbol.MoreConnections
import top.yukonga.miuix.kmp.icon.symbol.MoreSettings
import top.yukonga.miuix.kmp.icon.symbol.MortgageCalculator
import top.yukonga.miuix.kmp.icon.symbol.MotionPhoto
import top.yukonga.miuix.kmp.icon.symbol.Mouse
import top.yukonga.miuix.kmp.icon.symbol.MoveFile
import top.yukonga.miuix.kmp.icon.symbol.Movie
import top.yukonga.miuix.kmp.icon.symbol.MultiScreen
import top.yukonga.miuix.kmp.icon.symbol.MultiSelect
import top.yukonga.miuix.kmp.icon.symbol.MultiSplitScreen
import top.yukonga.miuix.kmp.icon.symbol.Music1
import top.yukonga.miuix.kmp.icon.symbol.Music2
import top.yukonga.miuix.kmp.icon.symbol.MyDevice
import top.yukonga.miuix.kmp.icon.symbol.MyFeedback
import top.yukonga.miuix.kmp.icon.symbol.MyServices
import top.yukonga.miuix.kmp.icon.symbol.NameCalculation
import top.yukonga.miuix.kmp.icon.symbol.NewMessage
import top.yukonga.miuix.kmp.icon.symbol.NewWindow
import top.yukonga.miuix.kmp.icon.symbol.Next
import top.yukonga.miuix.kmp.icon.symbol.NextForward
import top.yukonga.miuix.kmp.icon.symbol.NextSetCircleBottom
import top.yukonga.miuix.kmp.icon.symbol.NoCardSelected
import top.yukonga.miuix.kmp.icon.symbol.NoContent
import top.yukonga.miuix.kmp.icon.symbol.NoDrivingRestrictions
import top.yukonga.miuix.kmp.icon.symbol.NoNetwork1
import top.yukonga.miuix.kmp.icon.symbol.NoNetwork2
import top.yukonga.miuix.kmp.icon.symbol.NoOperation
import top.yukonga.miuix.kmp.icon.symbol.NoSunProtectionNeeded
import top.yukonga.miuix.kmp.icon.symbol.NotInterested
import top.yukonga.miuix.kmp.icon.symbol.NotSuitableForCarWash
import top.yukonga.miuix.kmp.icon.symbol.NotSusceptibleToCold
import top.yukonga.miuix.kmp.icon.symbol.Notes
import top.yukonga.miuix.kmp.icon.symbol.NotesFill
import top.yukonga.miuix.kmp.icon.symbol.NotificationMuted
import top.yukonga.miuix.kmp.icon.symbol.NotificationReminders
import top.yukonga.miuix.kmp.icon.symbol.Notifications
import top.yukonga.miuix.kmp.icon.symbol.NotificationsStatusBar
import top.yukonga.miuix.kmp.icon.symbol.NumeralSystemConversion
import top.yukonga.miuix.kmp.icon.symbol.NumericPasswordWithFrame
import top.yukonga.miuix.kmp.icon.symbol.OddNumberLicensePlateRestriction
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.OnThisDay
import top.yukonga.miuix.kmp.icon.symbol.OpenWithOtherApp
import top.yukonga.miuix.kmp.icon.symbol.OutdoorSports
import top.yukonga.miuix.kmp.icon.symbol.OuterScreenApps
import top.yukonga.miuix.kmp.icon.symbol.OverseasMusic
import top.yukonga.miuix.kmp.icon.symbol.PadDevice
import top.yukonga.miuix.kmp.icon.symbol.PadMyDevice
import top.yukonga.miuix.kmp.icon.symbol.PageDown
import top.yukonga.miuix.kmp.icon.symbol.PageUp
import top.yukonga.miuix.kmp.icon.symbol.Panorama
import top.yukonga.miuix.kmp.icon.symbol.PaperTexture
import top.yukonga.miuix.kmp.icon.symbol.Paste
import top.yukonga.miuix.kmp.icon.symbol.PasteEditPoint
import top.yukonga.miuix.kmp.icon.symbol.Pause
import top.yukonga.miuix.kmp.icon.symbol.PenPouch
import top.yukonga.miuix.kmp.icon.symbol.PersonalIncomeTaxCalculator
import top.yukonga.miuix.kmp.icon.symbol.Pet
import top.yukonga.miuix.kmp.icon.symbol.Phone
import top.yukonga.miuix.kmp.icon.symbol.PhoneBackupRestore
import top.yukonga.miuix.kmp.icon.symbol.PhoneIcon
import top.yukonga.miuix.kmp.icon.symbol.Photos
import top.yukonga.miuix.kmp.icon.symbol.Pin
import top.yukonga.miuix.kmp.icon.symbol.Play
import top.yukonga.miuix.kmp.icon.symbol.PlaybackSpeed
import top.yukonga.miuix.kmp.icon.symbol.Playlist
import top.yukonga.miuix.kmp.icon.symbol.Portrait
import top.yukonga.miuix.kmp.icon.symbol.Power
import top.yukonga.miuix.kmp.icon.symbol.Ppt
import top.yukonga.miuix.kmp.icon.symbol.PptNotes
import top.yukonga.miuix.kmp.icon.symbol.Print
import top.yukonga.miuix.kmp.icon.symbol.Printer
import top.yukonga.miuix.kmp.icon.symbol.Privacy
import top.yukonga.miuix.kmp.icon.symbol.PrivacyProtectionWatermark
import top.yukonga.miuix.kmp.icon.symbol.PrivacySecurity
import top.yukonga.miuix.kmp.icon.symbol.Processor
import top.yukonga.miuix.kmp.icon.symbol.Profile
import top.yukonga.miuix.kmp.icon.symbol.Prohibit
import top.yukonga.miuix.kmp.icon.symbol.Promotions
import top.yukonga.miuix.kmp.icon.symbol.QuickNotes
import top.yukonga.miuix.kmp.icon.symbol.QuietMode
import top.yukonga.miuix.kmp.icon.symbol.QuotationMarks
import top.yukonga.miuix.kmp.icon.symbol.Ram
import top.yukonga.miuix.kmp.icon.symbol.Raw
import top.yukonga.miuix.kmp.icon.symbol.Read
import top.yukonga.miuix.kmp.icon.symbol.RealEstateAgency
import top.yukonga.miuix.kmp.icon.symbol.RearScreen
import top.yukonga.miuix.kmp.icon.symbol.Recent
import top.yukonga.miuix.kmp.icon.symbol.RecentTasks
import top.yukonga.miuix.kmp.icon.symbol.Recording
import top.yukonga.miuix.kmp.icon.symbol.RecordingTape
import top.yukonga.miuix.kmp.icon.symbol.Redo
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
import top.yukonga.miuix.kmp.icon.symbol.Reset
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
import top.yukonga.miuix.kmp.icon.symbol.RightEarbud
import top.yukonga.miuix.kmp.icon.symbol.RightSplitScreen1
import top.yukonga.miuix.kmp.icon.symbol.RightSplitScreen2
import top.yukonga.miuix.kmp.icon.symbol.RingtoneMuted
import top.yukonga.miuix.kmp.icon.symbol.Rocket
import top.yukonga.miuix.kmp.icon.symbol.RotateLeft
import top.yukonga.miuix.kmp.icon.symbol.Router
import top.yukonga.miuix.kmp.icon.symbol.Satellite
import top.yukonga.miuix.kmp.icon.symbol.Save
import top.yukonga.miuix.kmp.icon.symbol.Scan
import top.yukonga.miuix.kmp.icon.symbol.Schedule
import top.yukonga.miuix.kmp.icon.symbol.ScheduleManagement
import top.yukonga.miuix.kmp.icon.symbol.ScreenCapture
import top.yukonga.miuix.kmp.icon.symbol.ScreenCasting
import top.yukonga.miuix.kmp.icon.symbol.ScreenMirroring
import top.yukonga.miuix.kmp.icon.symbol.ScreenRecording
import top.yukonga.miuix.kmp.icon.symbol.ScreenSize
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.SearchBoxClear
import top.yukonga.miuix.kmp.icon.symbol.SearchDevice
import top.yukonga.miuix.kmp.icon.symbol.Security1
import top.yukonga.miuix.kmp.icon.symbol.Security2
import top.yukonga.miuix.kmp.icon.symbol.SecurityEmergency
import top.yukonga.miuix.kmp.icon.symbol.SecurityStatus
import top.yukonga.miuix.kmp.icon.symbol.SelectAll
import top.yukonga.miuix.kmp.icon.symbol.SelfieLine1
import top.yukonga.miuix.kmp.icon.symbol.Send
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.icon.symbol.SharedMembers
import top.yukonga.miuix.kmp.icon.symbol.ShortVideo
import top.yukonga.miuix.kmp.icon.symbol.Show
import top.yukonga.miuix.kmp.icon.symbol.ShowSpeakerLabel
import top.yukonga.miuix.kmp.icon.symbol.Sidebar
import top.yukonga.miuix.kmp.icon.symbol.SidebarCollapse
import top.yukonga.miuix.kmp.icon.symbol.SidebarExpand
import top.yukonga.miuix.kmp.icon.symbol.SignalStrength
import top.yukonga.miuix.kmp.icon.symbol.SimilarFilter
import top.yukonga.miuix.kmp.icon.symbol.Sleep
import top.yukonga.miuix.kmp.icon.symbol.Slideshow
import top.yukonga.miuix.kmp.icon.symbol.SlowMotion
import top.yukonga.miuix.kmp.icon.symbol.SmallWindow
import top.yukonga.miuix.kmp.icon.symbol.SmallWindowFold
import top.yukonga.miuix.kmp.icon.symbol.SmartSpeakerWithScreen
import top.yukonga.miuix.kmp.icon.symbol.Smile
import top.yukonga.miuix.kmp.icon.symbol.Sort1
import top.yukonga.miuix.kmp.icon.symbol.Sort2
import top.yukonga.miuix.kmp.icon.symbol.SoundVibration
import top.yukonga.miuix.kmp.icon.symbol.SoundWave
import top.yukonga.miuix.kmp.icon.symbol.Speaker
import top.yukonga.miuix.kmp.icon.symbol.SpeedConversion
import top.yukonga.miuix.kmp.icon.symbol.SpeedPlayback0Point5x
import top.yukonga.miuix.kmp.icon.symbol.SpeedPlayback1x
import top.yukonga.miuix.kmp.icon.symbol.Starred
import top.yukonga.miuix.kmp.icon.symbol.Start
import top.yukonga.miuix.kmp.icon.symbol.Steps
import top.yukonga.miuix.kmp.icon.symbol.StereoSpeaker
import top.yukonga.miuix.kmp.icon.symbol.Stopwatch
import top.yukonga.miuix.kmp.icon.symbol.Store
import top.yukonga.miuix.kmp.icon.symbol.Stylus
import top.yukonga.miuix.kmp.icon.symbol.SubnetMask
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
import top.yukonga.miuix.kmp.icon.symbol.SystemPersonalization
import top.yukonga.miuix.kmp.icon.symbol.SystemUpdate
import top.yukonga.miuix.kmp.icon.symbol.Tags
import top.yukonga.miuix.kmp.icon.symbol.TakePhoto
import top.yukonga.miuix.kmp.icon.symbol.Talkback
import top.yukonga.miuix.kmp.icon.symbol.Tasks
import top.yukonga.miuix.kmp.icon.symbol.TemperatureConversion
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
import top.yukonga.miuix.kmp.icon.symbol.TimeLapse
import top.yukonga.miuix.kmp.icon.symbol.Timer
import top.yukonga.miuix.kmp.icon.symbol.ToggleControlShortcut
import top.yukonga.miuix.kmp.icon.symbol.TopDownloads
import top.yukonga.miuix.kmp.icon.symbol.TopNavigation
import top.yukonga.miuix.kmp.icon.symbol.TopSplitScreen1
import top.yukonga.miuix.kmp.icon.symbol.TopSplitScreen2
import top.yukonga.miuix.kmp.icon.symbol.Translate
import top.yukonga.miuix.kmp.icon.symbol.Trim
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.icon.symbol.Tv
import top.yukonga.miuix.kmp.icon.symbol.TvSoundbar
import top.yukonga.miuix.kmp.icon.symbol.TvStereo
import top.yukonga.miuix.kmp.icon.symbol.UmbrellaNeeded
import top.yukonga.miuix.kmp.icon.symbol.UmbrellaNotNeeded
import top.yukonga.miuix.kmp.icon.symbol.Underline
import top.yukonga.miuix.kmp.icon.symbol.Undo
import top.yukonga.miuix.kmp.icon.symbol.UniversalRemote
import top.yukonga.miuix.kmp.icon.symbol.Unlock
import top.yukonga.miuix.kmp.icon.symbol.Unpin
import top.yukonga.miuix.kmp.icon.symbol.Unstar
import top.yukonga.miuix.kmp.icon.symbol.Update
import top.yukonga.miuix.kmp.icon.symbol.UploadCloud
import top.yukonga.miuix.kmp.icon.symbol.UppercaseNumerals
import top.yukonga.miuix.kmp.icon.symbol.UsageExperienceEvaluation
import top.yukonga.miuix.kmp.icon.symbol.UsageHelp
import top.yukonga.miuix.kmp.icon.symbol.Usb
import top.yukonga.miuix.kmp.icon.symbol.UsbDriveBackupRestore
import top.yukonga.miuix.kmp.icon.symbol.VerticalSplit
import top.yukonga.miuix.kmp.icon.symbol.VerySusceptibleToCold
import top.yukonga.miuix.kmp.icon.symbol.Video
import top.yukonga.miuix.kmp.icon.symbol.Videography
import top.yukonga.miuix.kmp.icon.symbol.ViewInDocumentViewer
import top.yukonga.miuix.kmp.icon.symbol.ViewWatchOnWrist
import top.yukonga.miuix.kmp.icon.symbol.Vlog
import top.yukonga.miuix.kmp.icon.symbol.VolumeConversion
import top.yukonga.miuix.kmp.icon.symbol.VolumeOff
import top.yukonga.miuix.kmp.icon.symbol.VolumeUp
import top.yukonga.miuix.kmp.icon.symbol.Vr
import top.yukonga.miuix.kmp.icon.symbol.Waiting
import top.yukonga.miuix.kmp.icon.symbol.Wallet
import top.yukonga.miuix.kmp.icon.symbol.Wallpaper
import top.yukonga.miuix.kmp.icon.symbol.WearableUniversal
import top.yukonga.miuix.kmp.icon.symbol.WeatherForecastPlay
import top.yukonga.miuix.kmp.icon.symbol.Webcam
import top.yukonga.miuix.kmp.icon.symbol.Weeks
import top.yukonga.miuix.kmp.icon.symbol.WeightConversion
import top.yukonga.miuix.kmp.icon.symbol.WholeHouseAudio
import top.yukonga.miuix.kmp.icon.symbol.Widget
import top.yukonga.miuix.kmp.icon.symbol.Wifi63Bars
import top.yukonga.miuix.kmp.icon.symbol.Wifi73Bars
import top.yukonga.miuix.kmp.icon.symbol.WiredHdmi
import top.yukonga.miuix.kmp.icon.symbol.Wlan
import top.yukonga.miuix.kmp.icon.symbol.WlanTechnicalStandard
import top.yukonga.miuix.kmp.icon.symbol.WorldClock
import top.yukonga.miuix.kmp.icon.symbol.Xiaomi
import top.yukonga.miuix.kmp.icon.symbol.XiaomiCard
import top.yukonga.miuix.kmp.icon.symbol.XiaomiListen
import top.yukonga.miuix.kmp.icon.symbol.XiaomiOneFingerLink
import top.yukonga.miuix.kmp.icon.symbol.XiaomiSmartBand
import top.yukonga.miuix.kmp.icon.symbol.XiaomiWatchRound
import top.yukonga.miuix.kmp.icon.symbol.XiaomiWatchSquare
import top.yukonga.miuix.kmp.icon.symbol.Years
import top.yukonga.miuix.kmp.icon.symbol.ZoomOut
import top.yukonga.miuix.kmp.icon.symbol.ZoomRing
import top.yukonga.miuix.kmp.symbol.VariableSymbol

/**
 * Full Miuix Icons Symbol catalog (580 symbols from miuix-icons-symbol 0.9.5-rc05).
 */
internal data class MiuixIconEntry(
    val id: String,
    val label: String,
    val keywords: String,
    val symbol: VariableSymbol,
    val searchBlob: String = "$id $label $keywords".lowercase(),
)

internal object MiuixIconsCatalog {
    const val TOTAL_COUNT = 580

    @Volatile
    private var initialized = false

    fun peekCached(): List<MiuixIconEntry>? = if (initialized) entries else null

    suspend fun load(): List<MiuixIconEntry> {
        if (initialized) return entries
        return withContext(Dispatchers.Default) {
            entries.also { initialized = true }
        }
    }

    val entries: List<MiuixIconEntry> by lazy {
        initialized = true
        listOf(
            MiuixIconEntry("Search", "搜索", "Search 搜索 查找", MiuixIcons.Symbol.Search),
            MiuixIconEntry("Settings", "设置", "Settings 设置", MiuixIcons.Symbol.Settings),
            MiuixIconEntry("HomeScreen", "桌面", "HomeScreen Home Screen 桌面 主页 屏幕 截屏", MiuixIcons.Symbol.HomeScreen),
            MiuixIconEntry("HomeButton", "主页", "HomeButton Home Button 主页 桌面", MiuixIcons.Symbol.HomeButton),
            MiuixIconEntry("Scan", "扫一扫", "Scan 扫一扫 扫描 扫码", MiuixIcons.Symbol.Scan),
            MiuixIconEntry("AiScan", "AI 识屏", "AiScan Ai Scan AI 识屏 智能 ai 扫描 扫码", MiuixIcons.Symbol.AiScan),
            MiuixIconEntry("Ai", "AI", "Ai AI 智能 ai", MiuixIcons.Symbol.Ai),
            MiuixIconEntry("SuperXiaoai", "超级小爱", "SuperXiaoai Super Xiaoai 超级小爱", MiuixIcons.Symbol.SuperXiaoai),
            MiuixIconEntry("Translate", "翻译", "Translate 翻译", MiuixIcons.Symbol.Translate),
            MiuixIconEntry("Calculator", "计算器", "Calculator 计算器", MiuixIcons.Symbol.Calculator),
            MiuixIconEntry("Camera1", "相机", "Camera1 Camera 1 相机 拍照", MiuixIcons.Symbol.Camera1),
            MiuixIconEntry("Camera2", "拍照", "Camera2 Camera 2 拍照 相机", MiuixIcons.Symbol.Camera2),
            MiuixIconEntry("Photos", "相册", "Photos 相册", MiuixIcons.Symbol.Photos),
            MiuixIconEntry("Image", "图片", "Image 图片", MiuixIcons.Symbol.Image),
            MiuixIconEntry("Video", "视频", "Video 视频", MiuixIcons.Symbol.Video),
            MiuixIconEntry("Music1", "音乐", "Music1 Music 1 音乐", MiuixIcons.Symbol.Music1),
            MiuixIconEntry("Music2", "音频", "Music2 Music 2 音频 音乐", MiuixIcons.Symbol.Music2),
            MiuixIconEntry("Wlan", "Wi-Fi", "Wlan Wi-Fi wifi 无线 网络", MiuixIcons.Symbol.Wlan),
            MiuixIconEntry("Wifi63Bars", "Wi-Fi 6", "Wifi63Bars Wifi 63 Bars Wi-Fi 6 wifi 无线 网络", MiuixIcons.Symbol.Wifi63Bars),
            MiuixIconEntry("Wifi73Bars", "Wi-Fi 7", "Wifi73Bars Wifi 73 Bars Wi-Fi 7 wifi 无线 网络", MiuixIcons.Symbol.Wifi73Bars),
            MiuixIconEntry("Bluetooth", "蓝牙", "Bluetooth 蓝牙", MiuixIcons.Symbol.Bluetooth),
            MiuixIconEntry("Hotspot", "热点", "Hotspot 热点", MiuixIcons.Symbol.Hotspot),
            MiuixIconEntry("MobileNetwork", "移动网络", "MobileNetwork Mobile Network 移动网络 网络", MiuixIcons.Symbol.MobileNetwork),
            MiuixIconEntry("GlobalVpn", "VPN", "GlobalVpn Global Vpn VPN 代理 vpn", MiuixIcons.Symbol.GlobalVpn),
            MiuixIconEntry("Flashlight", "手电筒", "Flashlight 手电筒", MiuixIcons.Symbol.Flashlight),
            MiuixIconEntry("DisplayBrightness", "亮度", "DisplayBrightness Display Brightness 亮度 显示 屏幕", MiuixIcons.Symbol.DisplayBrightness),
            MiuixIconEntry("EyeProtection", "护眼", "EyeProtection Eye Protection 护眼 眼睛", MiuixIcons.Symbol.EyeProtection),
            MiuixIconEntry("Battery", "电池", "Battery 电池 电量", MiuixIcons.Symbol.Battery),
            MiuixIconEntry("BatteryPowerSavingMode", "省电", "BatteryPowerSavingMode Battery Power Saving Mode 省电 电池 电量 电源", MiuixIcons.Symbol.BatteryPowerSavingMode),
            MiuixIconEntry("Power", "电源", "Power 电源", MiuixIcons.Symbol.Power),
            MiuixIconEntry("BeastMode", "性能模式", "BeastMode Beast Mode 性能模式", MiuixIcons.Symbol.BeastMode),
            MiuixIconEntry("Lock", "锁定", "Lock 锁定 加密", MiuixIcons.Symbol.Lock),
            MiuixIconEntry("Unlock", "解锁", "Unlock 解锁", MiuixIcons.Symbol.Unlock),
            MiuixIconEntry("LockScreen", "锁屏", "LockScreen Lock Screen 锁屏 锁定 加密 屏幕 截屏", MiuixIcons.Symbol.LockScreen),
            MiuixIconEntry("Key", "钥匙", "Key 钥匙 密码", MiuixIcons.Symbol.Key),
            MiuixIconEntry("Privacy", "隐私", "Privacy 隐私", MiuixIcons.Symbol.Privacy),
            MiuixIconEntry("Security1", "安全", "Security1 Security 1 安全", MiuixIcons.Symbol.Security1),
            MiuixIconEntry("Security2", "防护", "Security2 Security 2 防护 安全", MiuixIcons.Symbol.Security2),
            MiuixIconEntry("FingerprintFacePassword", "指纹密码", "FingerprintFacePassword Fingerprint Face Password 指纹密码 密码", MiuixIcons.Symbol.FingerprintFacePassword),
            MiuixIconEntry("ScreenCapture", "截屏", "ScreenCapture Screen Capture 截屏 屏幕", MiuixIcons.Symbol.ScreenCapture),
            MiuixIconEntry("ScreenRecording", "录屏", "ScreenRecording Screen Recording 录屏 屏幕 截屏 录音", MiuixIcons.Symbol.ScreenRecording),
            MiuixIconEntry("ScreenCasting", "投屏", "ScreenCasting Screen Casting 投屏 屏幕 截屏", MiuixIcons.Symbol.ScreenCasting),
            MiuixIconEntry("ScreenMirroring", "镜像投屏", "ScreenMirroring Screen Mirroring 镜像投屏 屏幕 截屏", MiuixIcons.Symbol.ScreenMirroring),
            MiuixIconEntry("SmallWindow", "小窗", "SmallWindow Small Window 小窗 窗口", MiuixIcons.Symbol.SmallWindow),
            MiuixIconEntry("RecentTasks", "最近任务", "RecentTasks Recent Tasks 最近任务 待办", MiuixIcons.Symbol.RecentTasks),
            MiuixIconEntry("MultiSplitScreen", "多分屏", "MultiSplitScreen Multi Split Screen 多分屏 分屏 屏幕 截屏", MiuixIcons.Symbol.MultiSplitScreen),
            MiuixIconEntry("ControlCenter", "控制中心", "ControlCenter Control Center 控制中心 控制", MiuixIcons.Symbol.ControlCenter),
            MiuixIconEntry("Share", "分享", "Share 分享", MiuixIcons.Symbol.Share),
            MiuixIconEntry("Copy", "复制", "Copy 复制", MiuixIcons.Symbol.Copy),
            MiuixIconEntry("Paste", "粘贴", "Paste 粘贴", MiuixIcons.Symbol.Paste),
            MiuixIconEntry("Cut", "剪切", "Cut 剪切", MiuixIcons.Symbol.Cut),
            MiuixIconEntry("Link", "链接", "Link 链接", MiuixIcons.Symbol.Link),
            MiuixIconEntry("Bookmark", "书签", "Bookmark 书签", MiuixIcons.Symbol.Bookmark),
            MiuixIconEntry("Starred", "收藏", "Starred 收藏", MiuixIcons.Symbol.Starred),
            MiuixIconEntry("Favorites", "喜爱", "Favorites 喜爱", MiuixIcons.Symbol.Favorites),
            MiuixIconEntry("Pin", "置顶", "Pin 置顶", MiuixIcons.Symbol.Pin),
            MiuixIconEntry("Download", "下载", "Download 下载", MiuixIcons.Symbol.Download),
            MiuixIconEntry("UploadCloud", "云上传", "UploadCloud Upload Cloud 云上传 上传 云 云盘", MiuixIcons.Symbol.UploadCloud),
            MiuixIconEntry("CloudFill", "云端", "CloudFill Cloud Fill 云端 云 云盘", MiuixIcons.Symbol.CloudFill),
            MiuixIconEntry("Backup", "备份", "Backup 备份", MiuixIcons.Symbol.Backup),
            MiuixIconEntry("Folder", "文件夹", "Folder 文件夹", MiuixIcons.Symbol.Folder),
            MiuixIconEntry("File", "文件", "File 文件", MiuixIcons.Symbol.File),
            MiuixIconEntry("Document", "文档", "Document 文档", MiuixIcons.Symbol.Document),
            MiuixIconEntry("Notes", "笔记", "Notes 笔记", MiuixIcons.Symbol.Notes),
            MiuixIconEntry("QuickNotes", "速记", "QuickNotes Quick Notes 速记 笔记", MiuixIcons.Symbol.QuickNotes),
            MiuixIconEntry("Edit", "编辑", "Edit 编辑", MiuixIcons.Symbol.Edit),
            MiuixIconEntry("Delete", "删除", "Delete 删除", MiuixIcons.Symbol.Delete),
            MiuixIconEntry("Clear", "清理", "Clear 清理", MiuixIcons.Symbol.Clear),
            MiuixIconEntry("Refresh", "刷新", "Refresh 刷新", MiuixIcons.Symbol.Refresh),
            MiuixIconEntry("Reset", "重置", "Reset 重置", MiuixIcons.Symbol.Reset),
            MiuixIconEntry("Phone", "电话", "Phone 电话 手机", MiuixIcons.Symbol.Phone),
            MiuixIconEntry("Dialer", "拨号", "Dialer 拨号", MiuixIcons.Symbol.Dialer),
            MiuixIconEntry("Messages", "短信", "Messages 短信 消息", MiuixIcons.Symbol.Messages),
            MiuixIconEntry("Email", "邮件", "Email 邮件", MiuixIcons.Symbol.Email),
            MiuixIconEntry("Contacts", "联系人", "Contacts 联系人", MiuixIcons.Symbol.Contacts),
            MiuixIconEntry("Location", "定位", "Location 定位", MiuixIcons.Symbol.Location),
            MiuixIconEntry("Compass", "指南针", "Compass 指南针", MiuixIcons.Symbol.Compass),
            MiuixIconEntry("Car", "出行", "Car 出行 汽车", MiuixIcons.Symbol.Car),
            MiuixIconEntry("Wallet", "钱包", "Wallet 钱包", MiuixIcons.Symbol.Wallet),
            MiuixIconEntry("BankCard", "银行卡", "BankCard Bank Card 银行卡 银行 支付 卡片", MiuixIcons.Symbol.BankCard),
            MiuixIconEntry("MiHome", "米家", "MiHome Mi Home 米家 主页 桌面", MiuixIcons.Symbol.MiHome),
            MiuixIconEntry("Xiaomi", "小米", "Xiaomi 小米", MiuixIcons.Symbol.Xiaomi),
            MiuixIconEntry("Rocket", "加速", "Rocket 加速", MiuixIcons.Symbol.Rocket),
            MiuixIconEntry("CoolingFan", "散热", "CoolingFan Cooling Fan 散热 风扇", MiuixIcons.Symbol.CoolingFan),
            MiuixIconEntry("Router", "路由器", "Router 路由器", MiuixIcons.Symbol.Router),
            MiuixIconEntry("Alarm", "闹钟", "Alarm 闹钟", MiuixIcons.Symbol.Alarm),
            MiuixIconEntry("Timer", "计时器", "Timer 计时器 计时", MiuixIcons.Symbol.Timer),
            MiuixIconEntry("Stopwatch", "秒表", "Stopwatch 秒表", MiuixIcons.Symbol.Stopwatch),
            MiuixIconEntry("Schedule", "日程", "Schedule 日程", MiuixIcons.Symbol.Schedule),
            MiuixIconEntry("Date", "日期", "Date 日期", MiuixIcons.Symbol.Date),
            MiuixIconEntry("VolumeUp", "音量", "VolumeUp Volume Up 音量", MiuixIcons.Symbol.VolumeUp),
            MiuixIconEntry("VolumeOff", "静音", "VolumeOff Volume Off 静音 音量", MiuixIcons.Symbol.VolumeOff),
            MiuixIconEntry("MediaMuted", "媒体静音", "MediaMuted Media Muted 媒体静音 媒体", MiuixIcons.Symbol.MediaMuted),
            MiuixIconEntry("QuietMode", "勿扰", "QuietMode Quiet Mode 勿扰 静音", MiuixIcons.Symbol.QuietMode),
            MiuixIconEntry("Mic", "麦克风", "Mic 麦克风", MiuixIcons.Symbol.Mic),
            MiuixIconEntry("Recording", "录音", "Recording 录音 录屏", MiuixIcons.Symbol.Recording),
            MiuixIconEntry("Speaker", "扬声器", "Speaker 扬声器", MiuixIcons.Symbol.Speaker),
            MiuixIconEntry("Earphones", "耳机", "Earphones 耳机", MiuixIcons.Symbol.Earphones),
            MiuixIconEntry("GameConsole", "游戏", "GameConsole Game Console 游戏", MiuixIcons.Symbol.GameConsole),
            MiuixIconEntry("Tv", "电视", "Tv 电视", MiuixIcons.Symbol.Tv),
            MiuixIconEntry("Computer", "电脑", "Computer 电脑", MiuixIcons.Symbol.Computer),
            MiuixIconEntry("PadDevice", "平板", "PadDevice Pad Device 平板 设备", MiuixIcons.Symbol.PadDevice),
            MiuixIconEntry("Keyboard", "键盘", "Keyboard 键盘", MiuixIcons.Symbol.Keyboard),
            MiuixIconEntry("Mouse", "鼠标", "Mouse 鼠标", MiuixIcons.Symbol.Mouse),
            MiuixIconEntry("Usb", "USB", "Usb USB usb 调试", MiuixIcons.Symbol.Usb),
            MiuixIconEntry("Printer", "打印", "Printer 打印", MiuixIcons.Symbol.Printer),
            MiuixIconEntry("Theme", "主题", "Theme 主题", MiuixIcons.Symbol.Theme),
            MiuixIconEntry("Wallpaper", "壁纸", "Wallpaper 壁纸", MiuixIcons.Symbol.Wallpaper),
            MiuixIconEntry("Widget", "小部件", "Widget 小部件", MiuixIcons.Symbol.Widget),
            MiuixIconEntry("Google", "Google", "Google", MiuixIcons.Symbol.Google),
            MiuixIconEntry("GoogleLens", "智慧镜头", "GoogleLens Google Lens 智慧镜头", MiuixIcons.Symbol.GoogleLens),
            MiuixIconEntry("Store", "商店", "Store 商店", MiuixIcons.Symbol.Store),
            MiuixIconEntry("Gift", "礼物", "Gift 礼物", MiuixIcons.Symbol.Gift),
            MiuixIconEntry("Coupon", "优惠券", "Coupon 优惠券", MiuixIcons.Symbol.Coupon),
            MiuixIconEntry("Movie", "电影", "Movie 电影 影视", MiuixIcons.Symbol.Movie),
            MiuixIconEntry("Book", "图书", "Book 图书 书 阅读", MiuixIcons.Symbol.Book),
            MiuixIconEntry("MindMap", "思维导图", "MindMap Mind Map 思维导图", MiuixIcons.Symbol.MindMap),
            MiuixIconEntry("Tasks", "待办", "Tasks 待办", MiuixIcons.Symbol.Tasks),
            MiuixIconEntry("Notifications", "通知", "Notifications 通知", MiuixIcons.Symbol.Notifications),
            MiuixIconEntry("Info", "信息", "Info 信息", MiuixIcons.Symbol.Info),
            MiuixIconEntry("Help", "帮助", "Help 帮助", MiuixIcons.Symbol.Help),
            MiuixIconEntry("Add", "添加", "Add 添加", MiuixIcons.Symbol.Add),
            MiuixIconEntry("Ok", "确认", "Ok 确认", MiuixIcons.Symbol.Ok),
            MiuixIconEntry("Back", "返回", "Back 返回", MiuixIcons.Symbol.Back),
            MiuixIconEntry("Forward", "前进", "Forward 前进", MiuixIcons.Symbol.Forward),
            MiuixIconEntry("Menu", "菜单", "Menu 菜单", MiuixIcons.Symbol.Menu),
            MiuixIconEntry("More", "更多", "More 更多", MiuixIcons.Symbol.More),
            MiuixIconEntry("Filter", "筛选", "Filter 筛选", MiuixIcons.Symbol.Filter),
            MiuixIconEntry("Sort1", "排序", "Sort1 Sort 1 排序", MiuixIcons.Symbol.Sort1),
            MiuixIconEntry("Layers", "图层", "Layers 图层", MiuixIcons.Symbol.Layers),
            MiuixIconEntry("Tune", "调节", "Tune 调节", MiuixIcons.Symbol.Tune),
            MiuixIconEntry("Log1", "日志", "Log1 Log 1 日志", MiuixIcons.Symbol.Log1),
            MiuixIconEntry("Repair1", "修复", "Repair1 Repair 1 修复 维护", MiuixIcons.Symbol.Repair1),
            MiuixIconEntry("UniversalRemote", "万能遥控", "UniversalRemote Universal Remote 万能遥控 遥控", MiuixIcons.Symbol.UniversalRemote),
            MiuixIconEntry("Satellite", "卫星", "Satellite 卫星", MiuixIcons.Symbol.Satellite),
            MiuixIconEntry("SignalStrength", "信号", "SignalStrength Signal Strength 信号", MiuixIcons.Symbol.SignalStrength),
            MiuixIconEntry("AccessControl", "Access Control", "AccessControl Access Control 控制", MiuixIcons.Symbol.AccessControl),
            MiuixIconEntry("AccountsSync", "Accounts Sync", "AccountsSync Accounts Sync", MiuixIcons.Symbol.AccountsSync),
            MiuixIconEntry("Activity", "Activity", "Activity", MiuixIcons.Symbol.Activity),
            MiuixIconEntry("AddBookmark", "Add Bookmark", "AddBookmark Add Bookmark 书签", MiuixIcons.Symbol.AddBookmark),
            MiuixIconEntry("AddCircle", "Add Circle", "AddCircle Add Circle", MiuixIcons.Symbol.AddCircle),
            MiuixIconEntry("AddFolder", "Add Folder", "AddFolder Add Folder 文件夹", MiuixIcons.Symbol.AddFolder),
            MiuixIconEntry("AddMarker", "Add Marker", "AddMarker Add Marker", MiuixIcons.Symbol.AddMarker),
            MiuixIconEntry("AddSetCircleBottom", "Add Set Circle Bottom", "AddSetCircleBottom Add Set Circle Bottom", MiuixIcons.Symbol.AddSetCircleBottom),
            MiuixIconEntry("AddWindow", "Add Window", "AddWindow Add Window 窗口 小窗", MiuixIcons.Symbol.AddWindow),
            MiuixIconEntry("Address", "Address", "Address", MiuixIcons.Symbol.Address),
            MiuixIconEntry("AfterSalesPolicy", "After Sales Policy", "AfterSalesPolicy After Sales Policy", MiuixIcons.Symbol.AfterSalesPolicy),
            MiuixIconEntry("AiCall", "Ai Call", "AiCall Ai Call 智能 ai", MiuixIcons.Symbol.AiCall),
            MiuixIconEntry("AiWriting", "Ai Writing", "AiWriting Ai Writing 智能 ai", MiuixIcons.Symbol.AiWriting),
            MiuixIconEntry("AlarmMuted", "Alarm Muted", "AlarmMuted Alarm Muted 闹钟", MiuixIcons.Symbol.AlarmMuted),
            MiuixIconEntry("Album1", "Album 1", "Album1 Album 1 相册", MiuixIcons.Symbol.Album1),
            MiuixIconEntry("Album2", "Album 2", "Album2 Album 2 相册", MiuixIcons.Symbol.Album2),
            MiuixIconEntry("All", "All", "All", MiuixIcons.Symbol.All),
            MiuixIconEntry("AllSdCardData", "All Sd Card Data", "AllSdCardData All Sd Card Data 卡片", MiuixIcons.Symbol.AllSdCardData),
            MiuixIconEntry("Annotation", "Annotation", "Annotation", MiuixIcons.Symbol.Annotation),
            MiuixIconEntry("AnnotationSettings", "Annotation Settings", "AnnotationSettings Annotation Settings 设置", MiuixIcons.Symbol.AnnotationSettings),
            MiuixIconEntry("Answer", "Answer", "Answer", MiuixIcons.Symbol.Answer),
            MiuixIconEntry("AppData", "App Data", "AppData App Data", MiuixIcons.Symbol.AppData),
            MiuixIconEntry("AppRecording", "App Recording", "AppRecording App Recording 录音 录屏", MiuixIcons.Symbol.AppRecording),
            MiuixIconEntry("AppSettings", "App Settings", "AppSettings App Settings 设置", MiuixIcons.Symbol.AppSettings),
            MiuixIconEntry("AreaConversion", "Area Conversion", "AreaConversion Area Conversion", MiuixIcons.Symbol.AreaConversion),
            MiuixIconEntry("ArrowDown", "Arrow Down", "ArrowDown Arrow Down", MiuixIcons.Symbol.ArrowDown),
            MiuixIconEntry("Audio", "Audio", "Audio 音频", MiuixIcons.Symbol.Audio),
            MiuixIconEntry("AuthenticityCheck", "Authenticity Check", "AuthenticityCheck Authenticity Check", MiuixIcons.Symbol.AuthenticityCheck),
            MiuixIconEntry("Background", "Background", "Background", MiuixIcons.Symbol.Background),
            MiuixIconEntry("BackupData", "Backup Data", "BackupData Backup Data 备份", MiuixIcons.Symbol.BackupData),
            MiuixIconEntry("BankCards", "Bank Cards", "BankCards Bank Cards 银行 支付", MiuixIcons.Symbol.BankCards),
            MiuixIconEntry("BatteryNew100Charging", "Battery New 100 Charging", "BatteryNew100Charging Battery New 100 Charging 电池 电量", MiuixIcons.Symbol.BatteryNew100Charging),
            MiuixIconEntry("BatteryNew100Normal", "Battery New 100 Normal", "BatteryNew100Normal Battery New 100 Normal 电池 电量", MiuixIcons.Symbol.BatteryNew100Normal),
            MiuixIconEntry("BatteryNew10Charging", "Battery New 10 Charging", "BatteryNew10Charging Battery New 10 Charging 电池 电量", MiuixIcons.Symbol.BatteryNew10Charging),
            MiuixIconEntry("BatteryNew10Normal", "Battery New 10 Normal", "BatteryNew10Normal Battery New 10 Normal 电池 电量", MiuixIcons.Symbol.BatteryNew10Normal),
            MiuixIconEntry("BatteryNew20Charging", "Battery New 20 Charging", "BatteryNew20Charging Battery New 20 Charging 电池 电量", MiuixIcons.Symbol.BatteryNew20Charging),
            MiuixIconEntry("BatteryNew20Normal", "Battery New 20 Normal", "BatteryNew20Normal Battery New 20 Normal 电池 电量", MiuixIcons.Symbol.BatteryNew20Normal),
            MiuixIconEntry("BatteryNew30Charging", "Battery New 30 Charging", "BatteryNew30Charging Battery New 30 Charging 电池 电量", MiuixIcons.Symbol.BatteryNew30Charging),
            MiuixIconEntry("BatteryNew30Normal", "Battery New 30 Normal", "BatteryNew30Normal Battery New 30 Normal 电池 电量", MiuixIcons.Symbol.BatteryNew30Normal),
            MiuixIconEntry("BatteryNew40Charging", "Battery New 40 Charging", "BatteryNew40Charging Battery New 40 Charging 电池 电量", MiuixIcons.Symbol.BatteryNew40Charging),
            MiuixIconEntry("BatteryNew40Normal", "Battery New 40 Normal", "BatteryNew40Normal Battery New 40 Normal 电池 电量", MiuixIcons.Symbol.BatteryNew40Normal),
            MiuixIconEntry("BatteryNew50Charging", "Battery New 50 Charging", "BatteryNew50Charging Battery New 50 Charging 电池 电量", MiuixIcons.Symbol.BatteryNew50Charging),
            MiuixIconEntry("BatteryNew50Normal", "Battery New 50 Normal", "BatteryNew50Normal Battery New 50 Normal 电池 电量", MiuixIcons.Symbol.BatteryNew50Normal),
            MiuixIconEntry("BatteryNew60Charging", "Battery New 60 Charging", "BatteryNew60Charging Battery New 60 Charging 电池 电量", MiuixIcons.Symbol.BatteryNew60Charging),
            MiuixIconEntry("BatteryNew60Normal", "Battery New 60 Normal", "BatteryNew60Normal Battery New 60 Normal 电池 电量", MiuixIcons.Symbol.BatteryNew60Normal),
            MiuixIconEntry("BatteryNew70Charging", "Battery New 70 Charging", "BatteryNew70Charging Battery New 70 Charging 电池 电量", MiuixIcons.Symbol.BatteryNew70Charging),
            MiuixIconEntry("BatteryNew70Normal", "Battery New 70 Normal", "BatteryNew70Normal Battery New 70 Normal 电池 电量", MiuixIcons.Symbol.BatteryNew70Normal),
            MiuixIconEntry("BatteryNew80Charging", "Battery New 80 Charging", "BatteryNew80Charging Battery New 80 Charging 电池 电量", MiuixIcons.Symbol.BatteryNew80Charging),
            MiuixIconEntry("BatteryNew80Normal", "Battery New 80 Normal", "BatteryNew80Normal Battery New 80 Normal 电池 电量", MiuixIcons.Symbol.BatteryNew80Normal),
            MiuixIconEntry("BatteryNew90Charging", "Battery New 90 Charging", "BatteryNew90Charging Battery New 90 Charging 电池 电量", MiuixIcons.Symbol.BatteryNew90Charging),
            MiuixIconEntry("BatteryNew90Normal", "Battery New 90 Normal", "BatteryNew90Normal Battery New 90 Normal 电池 电量", MiuixIcons.Symbol.BatteryNew90Normal),
            MiuixIconEntry("Blacklist", "Blacklist", "Blacklist", MiuixIcons.Symbol.Blacklist),
            MiuixIconEntry("BlinkingPrompt", "Blinking Prompt", "BlinkingPrompt Blinking Prompt", MiuixIcons.Symbol.BlinkingPrompt),
            MiuixIconEntry("Blocklist", "Blocklist", "Blocklist", MiuixIcons.Symbol.Blocklist),
            MiuixIconEntry("BluetoothHeadphones", "Bluetooth Headphones", "BluetoothHeadphones Bluetooth Headphones 蓝牙", MiuixIcons.Symbol.BluetoothHeadphones),
            MiuixIconEntry("BluetoothMediaDevice", "Bluetooth Media Device", "BluetoothMediaDevice Bluetooth Media Device 蓝牙 媒体 设备", MiuixIcons.Symbol.BluetoothMediaDevice),
            MiuixIconEntry("BmiCalculator", "Bmi Calculator", "BmiCalculator Bmi Calculator 计算器", MiuixIcons.Symbol.BmiCalculator),
            MiuixIconEntry("BookCourseSchedule", "Book Course Schedule", "BookCourseSchedule Book Course Schedule 书 阅读 日程", MiuixIcons.Symbol.BookCourseSchedule),
            MiuixIconEntry("BookmarkSelected", "Bookmark Selected", "BookmarkSelected Bookmark Selected 书签", MiuixIcons.Symbol.BookmarkSelected),
            MiuixIconEntry("Bookmarked", "Bookmarked", "Bookmarked", MiuixIcons.Symbol.Bookmarked),
            MiuixIconEntry("BorderlessCanvas", "Borderless Canvas", "BorderlessCanvas Borderless Canvas", MiuixIcons.Symbol.BorderlessCanvas),
            MiuixIconEntry("BottomSplitScreen1", "Bottom Split Screen 1", "BottomSplitScreen1 Bottom Split Screen 1 分屏 屏幕 截屏", MiuixIcons.Symbol.BottomSplitScreen1),
            MiuixIconEntry("BottomSplitScreen2", "Bottom Split Screen 2", "BottomSplitScreen2 Bottom Split Screen 2 分屏 屏幕 截屏", MiuixIcons.Symbol.BottomSplitScreen2),
            MiuixIconEntry("BurstShot", "Burst Shot", "BurstShot Burst Shot", MiuixIcons.Symbol.BurstShot),
            MiuixIconEntry("CallOutMenu", "Call Out Menu", "CallOutMenu Call Out Menu 菜单", MiuixIcons.Symbol.CallOutMenu),
            MiuixIconEntry("CallRecording", "Call Recording", "CallRecording Call Recording 录音 录屏", MiuixIcons.Symbol.CallRecording),
            MiuixIconEntry("Calories", "Calories", "Calories", MiuixIcons.Symbol.Calories),
            MiuixIconEntry("CameraPhone", "Camera Phone", "CameraPhone Camera Phone 相机 拍照 电话 手机", MiuixIcons.Symbol.CameraPhone),
            MiuixIconEntry("Card12", "Card 12", "Card12 Card 12 卡片", MiuixIcons.Symbol.Card12),
            MiuixIconEntry("Card1SelectedPlus", "Card 1 Selected Plus", "Card1SelectedPlus Card 1 Selected Plus 卡片", MiuixIcons.Symbol.Card1SelectedPlus),
            MiuixIconEntry("Card22", "Card 22", "Card22 Card 22 卡片", MiuixIcons.Symbol.Card22),
            MiuixIconEntry("Card2SelectedPlus", "Card 2 Selected Plus", "Card2SelectedPlus Card 2 Selected Plus 卡片", MiuixIcons.Symbol.Card2SelectedPlus),
            MiuixIconEntry("Carrier", "Carrier", "Carrier", MiuixIcons.Symbol.Carrier),
            MiuixIconEntry("ChargingCase", "Charging Case", "ChargingCase Charging Case", MiuixIcons.Symbol.ChargingCase),
            MiuixIconEntry("ChevronBackward", "Chevron Backward", "ChevronBackward Chevron Backward", MiuixIcons.Symbol.ChevronBackward),
            MiuixIconEntry("ChevronForward", "Chevron Forward", "ChevronForward Chevron Forward", MiuixIcons.Symbol.ChevronForward),
            MiuixIconEntry("Child", "Child", "Child", MiuixIcons.Symbol.Child),
            MiuixIconEntry("ChildSafetyMode", "Child Safety Mode", "ChildSafetyMode Child Safety Mode", MiuixIcons.Symbol.ChildSafetyMode),
            MiuixIconEntry("CinematicEffect", "Cinematic Effect", "CinematicEffect Cinematic Effect", MiuixIcons.Symbol.CinematicEffect),
            MiuixIconEntry("Close1", "Close 1", "Close1 Close 1", MiuixIcons.Symbol.Close1),
            MiuixIconEntry("Close2", "Close 2", "Close2 Close 2", MiuixIcons.Symbol.Close2),
            MiuixIconEntry("Close3", "Close 3", "Close3 Close 3", MiuixIcons.Symbol.Close3),
            MiuixIconEntry("CloseSetCircleBottom", "Close Set Circle Bottom", "CloseSetCircleBottom Close Set Circle Bottom", MiuixIcons.Symbol.CloseSetCircleBottom),
            MiuixIconEntry("CollapseList", "Collapse List", "CollapseList Collapse List", MiuixIcons.Symbol.CollapseList),
            MiuixIconEntry("Community", "Community", "Community", MiuixIcons.Symbol.Community),
            MiuixIconEntry("Compress", "Compress", "Compress", MiuixIcons.Symbol.Compress),
            MiuixIconEntry("ComputerBackupRestore", "Computer Backup Restore", "ComputerBackupRestore Computer Backup Restore 电脑 备份", MiuixIcons.Symbol.ComputerBackupRestore),
            MiuixIconEntry("ConnectionSpeed", "Connection Speed", "ConnectionSpeed Connection Speed", MiuixIcons.Symbol.ConnectionSpeed),
            MiuixIconEntry("ContactsBook", "Contacts Book", "ContactsBook Contacts Book 联系人 书 阅读", MiuixIcons.Symbol.ContactsBook),
            MiuixIconEntry("ContactsCircle", "Contacts Circle", "ContactsCircle Contacts Circle 联系人", MiuixIcons.Symbol.ContactsCircle),
            MiuixIconEntry("ConvertFile", "Convert File", "ConvertFile Convert File 文件", MiuixIcons.Symbol.ConvertFile),
            MiuixIconEntry("ConvertToGif", "Convert To Gif", "ConvertToGif Convert To Gif", MiuixIcons.Symbol.ConvertToGif),
            MiuixIconEntry("CoolFeatures", "Cool Features", "CoolFeatures Cool Features", MiuixIcons.Symbol.CoolFeatures),
            MiuixIconEntry("CopyEditPoint", "Copy Edit Point", "CopyEditPoint Copy Edit Point 复制 编辑", MiuixIcons.Symbol.CopyEditPoint),
            MiuixIconEntry("CoverDisplay", "Cover Display", "CoverDisplay Cover Display 显示 屏幕", MiuixIcons.Symbol.CoverDisplay),
            MiuixIconEntry("Create", "Create", "Create", MiuixIcons.Symbol.Create),
            MiuixIconEntry("CreditSelection", "Credit Selection", "CreditSelection Credit Selection", MiuixIcons.Symbol.CreditSelection),
            MiuixIconEntry("Currency", "Currency", "Currency", MiuixIcons.Symbol.Currency),
            MiuixIconEntry("CurrencyConversion", "Currency Conversion", "CurrencyConversion Currency Conversion", MiuixIcons.Symbol.CurrencyConversion),
            MiuixIconEntry("Custom", "Custom", "Custom", MiuixIcons.Symbol.Custom),
            MiuixIconEntry("Cutout", "Cutout", "Cutout", MiuixIcons.Symbol.Cutout),
            MiuixIconEntry("Cycle", "Cycle", "Cycle", MiuixIcons.Symbol.Cycle),
            MiuixIconEntry("DailySelection", "Daily Selection", "DailySelection Daily Selection", MiuixIcons.Symbol.DailySelection),
            MiuixIconEntry("Data", "Data", "Data", MiuixIcons.Symbol.Data),
            MiuixIconEntry("DecorationMaintenance", "Decoration Maintenance", "DecorationMaintenance Decoration Maintenance", MiuixIcons.Symbol.DecorationMaintenance),
            MiuixIconEntry("DeletedApps", "Deleted Apps", "DeletedApps Deleted Apps", MiuixIcons.Symbol.DeletedApps),
            MiuixIconEntry("Desktop", "Desktop", "Desktop", MiuixIcons.Symbol.Desktop),
            MiuixIconEntry("Device", "Device", "Device 设备", MiuixIcons.Symbol.Device),
            MiuixIconEntry("DigitalStatistics", "Digital Statistics", "DigitalStatistics Digital Statistics", MiuixIcons.Symbol.DigitalStatistics),
            MiuixIconEntry("Discount", "Discount", "Discount", MiuixIcons.Symbol.Discount),
            MiuixIconEntry("DislikeSelected", "Dislike Selected", "DislikeSelected Dislike Selected", MiuixIcons.Symbol.DislikeSelected),
            MiuixIconEntry("DoodlePen", "Doodle Pen", "DoodlePen Doodle Pen", MiuixIcons.Symbol.DoodlePen),
            MiuixIconEntry("DrawerListHandle", "Drawer List Handle", "DrawerListHandle Drawer List Handle", MiuixIcons.Symbol.DrawerListHandle),
            MiuixIconEntry("ECard", "E Card", "ECard E Card 卡片", MiuixIcons.Symbol.ECard),
            MiuixIconEntry("EarphonesDisabled", "Earphones Disabled", "EarphonesDisabled Earphones Disabled 耳机", MiuixIcons.Symbol.EarphonesDisabled),
            MiuixIconEntry("EarphonesWithMicrophone", "Earphones With Microphone", "EarphonesWithMicrophone Earphones With Microphone 耳机", MiuixIcons.Symbol.EarphonesWithMicrophone),
            MiuixIconEntry("EditSelection", "Edit Selection", "EditSelection Edit Selection 编辑", MiuixIcons.Symbol.EditSelection),
            MiuixIconEntry("EditSubtitle", "Edit Subtitle", "EditSubtitle Edit Subtitle 编辑", MiuixIcons.Symbol.EditSubtitle),
            MiuixIconEntry("EducationTraining", "Education Training", "EducationTraining Education Training", MiuixIcons.Symbol.EducationTraining),
            MiuixIconEntry("Error1", "Error 1", "Error1 Error 1", MiuixIcons.Symbol.Error1),
            MiuixIconEntry("Error2", "Error 2", "Error2 Error 2", MiuixIcons.Symbol.Error2),
            MiuixIconEntry("ErrorCorrection", "Error Correction", "ErrorCorrection Error Correction", MiuixIcons.Symbol.ErrorCorrection),
            MiuixIconEntry("EvenNumberLicensePlateRestriction", "Even Number License Plate Restriction", "EvenNumberLicensePlateRestriction Even Number License Plate Restriction", MiuixIcons.Symbol.EvenNumberLicensePlateRestriction),
            MiuixIconEntry("ExpandLess", "Expand Less", "ExpandLess Expand Less", MiuixIcons.Symbol.ExpandLess),
            MiuixIconEntry("ExpandList", "Expand List", "ExpandList Expand List", MiuixIcons.Symbol.ExpandList),
            MiuixIconEntry("ExpandMore1", "Expand More 1", "ExpandMore1 Expand More 1", MiuixIcons.Symbol.ExpandMore1),
            MiuixIconEntry("ExpandMore2", "Expand More 2", "ExpandMore2 Expand More 2", MiuixIcons.Symbol.ExpandMore2),
            MiuixIconEntry("ExpandSetCircleBottom", "Expand Set Circle Bottom", "ExpandSetCircleBottom Expand Set Circle Bottom", MiuixIcons.Symbol.ExpandSetCircleBottom),
            MiuixIconEntry("ExpressDeliveryTakeout", "Express Delivery Takeout", "ExpressDeliveryTakeout Express Delivery Takeout", MiuixIcons.Symbol.ExpressDeliveryTakeout),
            MiuixIconEntry("Extract", "Extract", "Extract", MiuixIcons.Symbol.Extract),
            MiuixIconEntry("Face", "Face", "Face", MiuixIcons.Symbol.Face),
            MiuixIconEntry("FavoritesFill", "Favorites Fill", "FavoritesFill Favorites Fill", MiuixIcons.Symbol.FavoritesFill),
            MiuixIconEntry("Feedback1", "Feedback 1", "Feedback1 Feedback 1", MiuixIcons.Symbol.Feedback1),
            MiuixIconEntry("Feedback2", "Feedback 2", "Feedback2 Feedback 2", MiuixIcons.Symbol.Feedback2),
            MiuixIconEntry("FileDownloads", "File Downloads", "FileDownloads File Downloads 文件", MiuixIcons.Symbol.FileDownloads),
            MiuixIconEntry("Financial", "Financial", "Financial", MiuixIcons.Symbol.Financial),
            MiuixIconEntry("FitToScreen", "Fit To Screen", "FitToScreen Fit To Screen 屏幕 截屏", MiuixIcons.Symbol.FitToScreen),
            MiuixIconEntry("FlipPhone", "Flip Phone", "FlipPhone Flip Phone 电话 手机", MiuixIcons.Symbol.FlipPhone),
            MiuixIconEntry("FlipRight", "Flip Right", "FlipRight Flip Right", MiuixIcons.Symbol.FlipRight),
            MiuixIconEntry("FolderFill", "Folder Fill", "FolderFill Folder Fill 文件夹", MiuixIcons.Symbol.FolderFill),
            MiuixIconEntry("FoldingScreenMyDevice", "Folding Screen My Device", "FoldingScreenMyDevice Folding Screen My Device 屏幕 截屏 设备", MiuixIcons.Symbol.FoldingScreenMyDevice),
            MiuixIconEntry("FreezePanes", "Freeze Panes", "FreezePanes Freeze Panes", MiuixIcons.Symbol.FreezePanes),
            MiuixIconEntry("FrequentlyUsed", "Frequently Used", "FrequentlyUsed Frequently Used", MiuixIcons.Symbol.FrequentlyUsed),
            MiuixIconEntry("FullScreen", "Full Screen", "FullScreen Full Screen 屏幕 截屏", MiuixIcons.Symbol.FullScreen),
            MiuixIconEntry("GeneratePdf", "Generate Pdf", "GeneratePdf Generate Pdf", MiuixIcons.Symbol.GeneratePdf),
            MiuixIconEntry("GesturePassword", "Gesture Password", "GesturePassword Gesture Password 密码", MiuixIcons.Symbol.GesturePassword),
            MiuixIconEntry("Gif", "Gif", "Gif", MiuixIcons.Symbol.Gif),
            MiuixIconEntry("Glasses", "Glasses", "Glasses", MiuixIcons.Symbol.Glasses),
            MiuixIconEntry("GridView", "Grid View", "GridView Grid View", MiuixIcons.Symbol.GridView),
            MiuixIconEntry("HandwritingCalculator", "Handwriting Calculator", "HandwritingCalculator Handwriting Calculator 计算器", MiuixIcons.Symbol.HandwritingCalculator),
            MiuixIconEntry("HangUp", "Hang Up", "HangUp Hang Up", MiuixIcons.Symbol.HangUp),
            MiuixIconEntry("HapticIntensity", "Haptic Intensity", "HapticIntensity Haptic Intensity", MiuixIcons.Symbol.HapticIntensity),
            MiuixIconEntry("Hd", "Hd", "Hd", MiuixIcons.Symbol.Hd),
            MiuixIconEntry("HealthyPhoneUsage", "Healthy Phone Usage", "HealthyPhoneUsage Healthy Phone Usage 电话 手机", MiuixIcons.Symbol.HealthyPhoneUsage),
            MiuixIconEntry("HearingAid", "Hearing Aid", "HearingAid Hearing Aid", MiuixIcons.Symbol.HearingAid),
            MiuixIconEntry("Hide", "Hide", "Hide 隐藏", MiuixIcons.Symbol.Hide),
            MiuixIconEntry("HideSpeakerLabel", "Hide Speaker Label", "HideSpeakerLabel Hide Speaker Label 隐藏 扬声器", MiuixIcons.Symbol.HideSpeakerLabel),
            MiuixIconEntry("HighRiskCall", "High Risk Call", "HighRiskCall High Risk Call", MiuixIcons.Symbol.HighRiskCall),
            MiuixIconEntry("HighlighterPen", "Highlighter Pen", "HighlighterPen Highlighter Pen", MiuixIcons.Symbol.HighlighterPen),
            MiuixIconEntry("HorizontalSplit", "Horizontal Split", "HorizontalSplit Horizontal Split 分屏", MiuixIcons.Symbol.HorizontalSplit),
            MiuixIconEntry("HtmlViewer", "Html Viewer", "HtmlViewer Html Viewer", MiuixIcons.Symbol.HtmlViewer),
            MiuixIconEntry("HybridPasswordWithFrame", "Hybrid Password With Frame", "HybridPasswordWithFrame Hybrid Password With Frame 密码", MiuixIcons.Symbol.HybridPasswordWithFrame),
            MiuixIconEntry("IcMultiSplitScreen", "Ic Multi Split Screen", "IcMultiSplitScreen Ic Multi Split Screen 分屏 屏幕 截屏", MiuixIcons.Symbol.IcMultiSplitScreen),
            MiuixIconEntry("IcReference", "Ic Reference", "IcReference Ic Reference", MiuixIcons.Symbol.IcReference),
            MiuixIconEntry("IcSmallWindow", "Ic Small Window", "IcSmallWindow Ic Small Window 小窗 窗口", MiuixIcons.Symbol.IcSmallWindow),
            MiuixIconEntry("IcSmallWindowLandscape", "Ic Small Window Landscape", "IcSmallWindowLandscape Ic Small Window Landscape 小窗 窗口", MiuixIcons.Symbol.IcSmallWindowLandscape),
            MiuixIconEntry("IcSplitScreenHorizontal", "Ic Split Screen Horizontal", "IcSplitScreenHorizontal Ic Split Screen Horizontal 分屏 屏幕 截屏", MiuixIcons.Symbol.IcSplitScreenHorizontal),
            MiuixIconEntry("IcSplitScreenVertical", "Ic Split Screen Vertical", "IcSplitScreenVertical Ic Split Screen Vertical 分屏 屏幕 截屏", MiuixIcons.Symbol.IcSplitScreenVertical),
            MiuixIconEntry("IdCard", "Id Card", "IdCard Id Card 卡片", MiuixIcons.Symbol.IdCard),
            MiuixIconEntry("Import", "Import", "Import", MiuixIcons.Symbol.Import),
            MiuixIconEntry("IndoorSports", "Indoor Sports", "IndoorSports Indoor Sports", MiuixIcons.Symbol.IndoorSports),
            MiuixIconEntry("Install", "Install", "Install", MiuixIcons.Symbol.Install),
            MiuixIconEntry("InsufficientCloudStorageSpace", "Insufficient Cloud Storage Space", "InsufficientCloudStorageSpace Insufficient Cloud Storage Space 云 云盘", MiuixIcons.Symbol.InsufficientCloudStorageSpace),
            MiuixIconEntry("InsuranceFinance", "Insurance Finance", "InsuranceFinance Insurance Finance", MiuixIcons.Symbol.InsuranceFinance),
            MiuixIconEntry("IpAddress", "Ip Address", "IpAddress Ip Address", MiuixIcons.Symbol.IpAddress),
            MiuixIconEntry("Iphone", "Iphone", "Iphone", MiuixIcons.Symbol.Iphone),
            MiuixIconEntry("Item", "Item", "Item", MiuixIcons.Symbol.Item),
            MiuixIconEntry("JumpNext", "Jump Next", "JumpNext Jump Next", MiuixIcons.Symbol.JumpNext),
            MiuixIconEntry("JumpPrevious", "Jump Previous", "JumpPrevious Jump Previous", MiuixIcons.Symbol.JumpPrevious),
            MiuixIconEntry("JumpToRecording", "Jump To Recording", "JumpToRecording Jump To Recording 录音 录屏", MiuixIcons.Symbol.JumpToRecording),
            MiuixIconEntry("KeyboardMouseSharing", "Keyboard Mouse Sharing", "KeyboardMouseSharing Keyboard Mouse Sharing 键盘 鼠标", MiuixIcons.Symbol.KeyboardMouseSharing),
            MiuixIconEntry("KeyboardStylus", "Keyboard Stylus", "KeyboardStylus Keyboard Stylus 键盘", MiuixIcons.Symbol.KeyboardStylus),
            MiuixIconEntry("LargeScreenZone", "Large Screen Zone", "LargeScreenZone Large Screen Zone 屏幕 截屏", MiuixIcons.Symbol.LargeScreenZone),
            MiuixIconEntry("LeftEarbud", "Left Earbud", "LeftEarbud Left Earbud", MiuixIcons.Symbol.LeftEarbud),
            MiuixIconEntry("LeftSplitScreen1", "Left Split Screen 1", "LeftSplitScreen1 Left Split Screen 1 分屏 屏幕 截屏", MiuixIcons.Symbol.LeftSplitScreen1),
            MiuixIconEntry("LeftSplitScreen2", "Left Split Screen 2", "LeftSplitScreen2 Left Split Screen 2 分屏 屏幕 截屏", MiuixIcons.Symbol.LeftSplitScreen2),
            MiuixIconEntry("LeicaMoment", "Leica Moment", "LeicaMoment Leica Moment", MiuixIcons.Symbol.LeicaMoment),
            MiuixIconEntry("LengthConversion", "Length Conversion", "LengthConversion Length Conversion", MiuixIcons.Symbol.LengthConversion),
            MiuixIconEntry("Level", "Level", "Level", MiuixIcons.Symbol.Level),
            MiuixIconEntry("LikeSelected", "Like Selected", "LikeSelected Like Selected", MiuixIcons.Symbol.LikeSelected),
            MiuixIconEntry("ListView", "List View", "ListView List View", MiuixIcons.Symbol.ListView),
            MiuixIconEntry("LoanPromotion", "Loan Promotion", "LoanPromotion Loan Promotion", MiuixIcons.Symbol.LoanPromotion),
            MiuixIconEntry("Log2", "Log 2", "Log2 Log 2 日志", MiuixIcons.Symbol.Log2),
            MiuixIconEntry("MagicClone", "Magic Clone", "MagicClone Magic Clone", MiuixIcons.Symbol.MagicClone),
            MiuixIconEntry("Maintenance", "Maintenance", "Maintenance", MiuixIcons.Symbol.Maintenance),
            MiuixIconEntry("MapAlbum", "Map Album", "MapAlbum Map Album 相册", MiuixIcons.Symbol.MapAlbum),
            MiuixIconEntry("MarkAllAsRead", "Mark All As Read", "MarkAllAsRead Mark All As Read", MiuixIcons.Symbol.MarkAllAsRead),
            MiuixIconEntry("MarkAsRead", "Mark As Read", "MarkAsRead Mark As Read", MiuixIcons.Symbol.MarkAsRead),
            MiuixIconEntry("MarkAsUnread", "Mark As Unread", "MarkAsUnread Mark As Unread", MiuixIcons.Symbol.MarkAsUnread),
            MiuixIconEntry("MemoryFunction", "Memory Function", "MemoryFunction Memory Function", MiuixIcons.Symbol.MemoryFunction),
            MiuixIconEntry("Merge", "Merge", "Merge", MiuixIcons.Symbol.Merge),
            MiuixIconEntry("MicSlash", "Mic Slash", "MicSlash Mic Slash 麦克风", MiuixIcons.Symbol.MicSlash),
            MiuixIconEntry("Microphone", "Microphone", "Microphone", MiuixIcons.Symbol.Microphone),
            MiuixIconEntry("MiniDrama", "Mini Drama", "MiniDrama Mini Drama", MiuixIcons.Symbol.MiniDrama),
            MiuixIconEntry("Moments", "Moments", "Moments", MiuixIcons.Symbol.Moments),
            MiuixIconEntry("Months", "Months", "Months", MiuixIcons.Symbol.Months),
            MiuixIconEntry("MoreCircle", "More Circle", "MoreCircle More Circle", MiuixIcons.Symbol.MoreCircle),
            MiuixIconEntry("MoreConnections", "More Connections", "MoreConnections More Connections", MiuixIcons.Symbol.MoreConnections),
            MiuixIconEntry("MoreSettings", "More Settings", "MoreSettings More Settings 设置", MiuixIcons.Symbol.MoreSettings),
            MiuixIconEntry("MortgageCalculator", "Mortgage Calculator", "MortgageCalculator Mortgage Calculator 计算器", MiuixIcons.Symbol.MortgageCalculator),
            MiuixIconEntry("MotionPhoto", "Motion Photo", "MotionPhoto Motion Photo 照片", MiuixIcons.Symbol.MotionPhoto),
            MiuixIconEntry("MoveFile", "Move File", "MoveFile Move File 文件", MiuixIcons.Symbol.MoveFile),
            MiuixIconEntry("MultiScreen", "Multi Screen", "MultiScreen Multi Screen 屏幕 截屏", MiuixIcons.Symbol.MultiScreen),
            MiuixIconEntry("MultiSelect", "Multi Select", "MultiSelect Multi Select", MiuixIcons.Symbol.MultiSelect),
            MiuixIconEntry("MyDevice", "My Device", "MyDevice My Device 设备", MiuixIcons.Symbol.MyDevice),
            MiuixIconEntry("MyFeedback", "My Feedback", "MyFeedback My Feedback", MiuixIcons.Symbol.MyFeedback),
            MiuixIconEntry("MyServices", "My Services", "MyServices My Services", MiuixIcons.Symbol.MyServices),
            MiuixIconEntry("NameCalculation", "Name Calculation", "NameCalculation Name Calculation", MiuixIcons.Symbol.NameCalculation),
            MiuixIconEntry("NewMessage", "New Message", "NewMessage New Message", MiuixIcons.Symbol.NewMessage),
            MiuixIconEntry("NewWindow", "New Window", "NewWindow New Window 窗口 小窗", MiuixIcons.Symbol.NewWindow),
            MiuixIconEntry("Next", "Next", "Next", MiuixIcons.Symbol.Next),
            MiuixIconEntry("NextForward", "Next Forward", "NextForward Next Forward", MiuixIcons.Symbol.NextForward),
            MiuixIconEntry("NextSetCircleBottom", "Next Set Circle Bottom", "NextSetCircleBottom Next Set Circle Bottom", MiuixIcons.Symbol.NextSetCircleBottom),
            MiuixIconEntry("NoCardSelected", "No Card Selected", "NoCardSelected No Card Selected 卡片", MiuixIcons.Symbol.NoCardSelected),
            MiuixIconEntry("NoContent", "No Content", "NoContent No Content", MiuixIcons.Symbol.NoContent),
            MiuixIconEntry("NoDrivingRestrictions", "No Driving Restrictions", "NoDrivingRestrictions No Driving Restrictions", MiuixIcons.Symbol.NoDrivingRestrictions),
            MiuixIconEntry("NoNetwork1", "No Network 1", "NoNetwork1 No Network 1 网络", MiuixIcons.Symbol.NoNetwork1),
            MiuixIconEntry("NoNetwork2", "No Network 2", "NoNetwork2 No Network 2 网络", MiuixIcons.Symbol.NoNetwork2),
            MiuixIconEntry("NoOperation", "No Operation", "NoOperation No Operation", MiuixIcons.Symbol.NoOperation),
            MiuixIconEntry("NoSunProtectionNeeded", "No Sun Protection Needed", "NoSunProtectionNeeded No Sun Protection Needed", MiuixIcons.Symbol.NoSunProtectionNeeded),
            MiuixIconEntry("NotInterested", "Not Interested", "NotInterested Not Interested", MiuixIcons.Symbol.NotInterested),
            MiuixIconEntry("NotSuitableForCarWash", "Not Suitable For Car Wash", "NotSuitableForCarWash Not Suitable For Car Wash 汽车 出行", MiuixIcons.Symbol.NotSuitableForCarWash),
            MiuixIconEntry("NotSusceptibleToCold", "Not Susceptible To Cold", "NotSusceptibleToCold Not Susceptible To Cold", MiuixIcons.Symbol.NotSusceptibleToCold),
            MiuixIconEntry("NotesFill", "Notes Fill", "NotesFill Notes Fill 笔记", MiuixIcons.Symbol.NotesFill),
            MiuixIconEntry("NotificationMuted", "Notification Muted", "NotificationMuted Notification Muted 通知", MiuixIcons.Symbol.NotificationMuted),
            MiuixIconEntry("NotificationReminders", "Notification Reminders", "NotificationReminders Notification Reminders 通知", MiuixIcons.Symbol.NotificationReminders),
            MiuixIconEntry("NotificationsStatusBar", "Notifications Status Bar", "NotificationsStatusBar Notifications Status Bar 通知", MiuixIcons.Symbol.NotificationsStatusBar),
            MiuixIconEntry("NumeralSystemConversion", "Numeral System Conversion", "NumeralSystemConversion Numeral System Conversion", MiuixIcons.Symbol.NumeralSystemConversion),
            MiuixIconEntry("NumericPasswordWithFrame", "Numeric Password With Frame", "NumericPasswordWithFrame Numeric Password With Frame 密码", MiuixIcons.Symbol.NumericPasswordWithFrame),
            MiuixIconEntry("OddNumberLicensePlateRestriction", "Odd Number License Plate Restriction", "OddNumberLicensePlateRestriction Odd Number License Plate Restriction", MiuixIcons.Symbol.OddNumberLicensePlateRestriction),
            MiuixIconEntry("OnThisDay", "On This Day", "OnThisDay On This Day", MiuixIcons.Symbol.OnThisDay),
            MiuixIconEntry("OpenWithOtherApp", "Open With Other App", "OpenWithOtherApp Open With Other App", MiuixIcons.Symbol.OpenWithOtherApp),
            MiuixIconEntry("OutdoorSports", "Outdoor Sports", "OutdoorSports Outdoor Sports", MiuixIcons.Symbol.OutdoorSports),
            MiuixIconEntry("OuterScreenApps", "Outer Screen Apps", "OuterScreenApps Outer Screen Apps 屏幕 截屏", MiuixIcons.Symbol.OuterScreenApps),
            MiuixIconEntry("OverseasMusic", "Overseas Music", "OverseasMusic Overseas Music 音乐", MiuixIcons.Symbol.OverseasMusic),
            MiuixIconEntry("PadMyDevice", "Pad My Device", "PadMyDevice Pad My Device 平板 设备", MiuixIcons.Symbol.PadMyDevice),
            MiuixIconEntry("PageDown", "Page Down", "PageDown Page Down", MiuixIcons.Symbol.PageDown),
            MiuixIconEntry("PageUp", "Page Up", "PageUp Page Up", MiuixIcons.Symbol.PageUp),
            MiuixIconEntry("Panorama", "Panorama", "Panorama", MiuixIcons.Symbol.Panorama),
            MiuixIconEntry("PaperTexture", "Paper Texture", "PaperTexture Paper Texture", MiuixIcons.Symbol.PaperTexture),
            MiuixIconEntry("PasteEditPoint", "Paste Edit Point", "PasteEditPoint Paste Edit Point 粘贴 编辑", MiuixIcons.Symbol.PasteEditPoint),
            MiuixIconEntry("Pause", "Pause", "Pause 暂停", MiuixIcons.Symbol.Pause),
            MiuixIconEntry("PenPouch", "Pen Pouch", "PenPouch Pen Pouch", MiuixIcons.Symbol.PenPouch),
            MiuixIconEntry("PersonalIncomeTaxCalculator", "Personal Income Tax Calculator", "PersonalIncomeTaxCalculator Personal Income Tax Calculator 计算器", MiuixIcons.Symbol.PersonalIncomeTaxCalculator),
            MiuixIconEntry("Pet", "Pet", "Pet", MiuixIcons.Symbol.Pet),
            MiuixIconEntry("PhoneBackupRestore", "Phone Backup Restore", "PhoneBackupRestore Phone Backup Restore 电话 手机 备份", MiuixIcons.Symbol.PhoneBackupRestore),
            MiuixIconEntry("PhoneIcon", "Phone Icon", "PhoneIcon Phone Icon 电话 手机", MiuixIcons.Symbol.PhoneIcon),
            MiuixIconEntry("Play", "Play", "Play 播放", MiuixIcons.Symbol.Play),
            MiuixIconEntry("PlaybackSpeed", "Playback Speed", "PlaybackSpeed Playback Speed", MiuixIcons.Symbol.PlaybackSpeed),
            MiuixIconEntry("Playlist", "Playlist", "Playlist", MiuixIcons.Symbol.Playlist),
            MiuixIconEntry("Portrait", "Portrait", "Portrait", MiuixIcons.Symbol.Portrait),
            MiuixIconEntry("Ppt", "Ppt", "Ppt", MiuixIcons.Symbol.Ppt),
            MiuixIconEntry("PptNotes", "Ppt Notes", "PptNotes Ppt Notes 笔记", MiuixIcons.Symbol.PptNotes),
            MiuixIconEntry("Print", "Print", "Print", MiuixIcons.Symbol.Print),
            MiuixIconEntry("PrivacyProtectionWatermark", "Privacy Protection Watermark", "PrivacyProtectionWatermark Privacy Protection Watermark 隐私", MiuixIcons.Symbol.PrivacyProtectionWatermark),
            MiuixIconEntry("PrivacySecurity", "Privacy Security", "PrivacySecurity Privacy Security 隐私 安全", MiuixIcons.Symbol.PrivacySecurity),
            MiuixIconEntry("Processor", "Processor", "Processor", MiuixIcons.Symbol.Processor),
            MiuixIconEntry("Profile", "Profile", "Profile", MiuixIcons.Symbol.Profile),
            MiuixIconEntry("Prohibit", "Prohibit", "Prohibit", MiuixIcons.Symbol.Prohibit),
            MiuixIconEntry("Promotions", "Promotions", "Promotions", MiuixIcons.Symbol.Promotions),
            MiuixIconEntry("QuotationMarks", "Quotation Marks", "QuotationMarks Quotation Marks", MiuixIcons.Symbol.QuotationMarks),
            MiuixIconEntry("Ram", "Ram", "Ram", MiuixIcons.Symbol.Ram),
            MiuixIconEntry("Raw", "Raw", "Raw", MiuixIcons.Symbol.Raw),
            MiuixIconEntry("Read", "Read", "Read", MiuixIcons.Symbol.Read),
            MiuixIconEntry("RealEstateAgency", "Real Estate Agency", "RealEstateAgency Real Estate Agency", MiuixIcons.Symbol.RealEstateAgency),
            MiuixIconEntry("RearScreen", "Rear Screen", "RearScreen Rear Screen 屏幕 截屏", MiuixIcons.Symbol.RearScreen),
            MiuixIconEntry("Recent", "Recent", "Recent", MiuixIcons.Symbol.Recent),
            MiuixIconEntry("RecordingTape", "Recording Tape", "RecordingTape Recording Tape 录音 录屏", MiuixIcons.Symbol.RecordingTape),
            MiuixIconEntry("Redo", "Redo", "Redo", MiuixIcons.Symbol.Redo),
            MiuixIconEntry("Remove1", "Remove 1", "Remove1 Remove 1", MiuixIcons.Symbol.Remove1),
            MiuixIconEntry("Remove2", "Remove 2", "Remove2 Remove 2", MiuixIcons.Symbol.Remove2),
            MiuixIconEntry("RemoveContact", "Remove Contact", "RemoveContact Remove Contact", MiuixIcons.Symbol.RemoveContact),
            MiuixIconEntry("Rename", "Rename", "Rename", MiuixIcons.Symbol.Rename),
            MiuixIconEntry("Repair2", "Repair 2", "Repair2 Repair 2 修复 维护", MiuixIcons.Symbol.Repair2),
            MiuixIconEntry("RepairMode", "Repair Mode", "RepairMode Repair Mode 修复 维护", MiuixIcons.Symbol.RepairMode),
            MiuixIconEntry("RepairPricing", "Repair Pricing", "RepairPricing Repair Pricing 修复 维护", MiuixIcons.Symbol.RepairPricing),
            MiuixIconEntry("Replace", "Replace", "Replace", MiuixIcons.Symbol.Replace),
            MiuixIconEntry("Reply", "Reply", "Reply", MiuixIcons.Symbol.Reply),
            MiuixIconEntry("ReplyAll", "Reply All", "ReplyAll Reply All", MiuixIcons.Symbol.ReplyAll),
            MiuixIconEntry("Report", "Report", "Report", MiuixIcons.Symbol.Report),
            MiuixIconEntry("Resolution", "Resolution", "Resolution", MiuixIcons.Symbol.Resolution),
            MiuixIconEntry("Restricted0", "Restricted 0", "Restricted0 Restricted 0", MiuixIcons.Symbol.Restricted0),
            MiuixIconEntry("Restricted1", "Restricted 1", "Restricted1 Restricted 1", MiuixIcons.Symbol.Restricted1),
            MiuixIconEntry("Restricted16", "Restricted 16", "Restricted16 Restricted 16", MiuixIcons.Symbol.Restricted16),
            MiuixIconEntry("Restricted2", "Restricted 2", "Restricted2 Restricted 2", MiuixIcons.Symbol.Restricted2),
            MiuixIconEntry("Restricted27", "Restricted 27", "Restricted27 Restricted 27", MiuixIcons.Symbol.Restricted27),
            MiuixIconEntry("Restricted3", "Restricted 3", "Restricted3 Restricted 3", MiuixIcons.Symbol.Restricted3),
            MiuixIconEntry("Restricted38", "Restricted 38", "Restricted38 Restricted 38", MiuixIcons.Symbol.Restricted38),
            MiuixIconEntry("Restricted4", "Restricted 4", "Restricted4 Restricted 4", MiuixIcons.Symbol.Restricted4),
            MiuixIconEntry("Restricted49", "Restricted 49", "Restricted49 Restricted 49", MiuixIcons.Symbol.Restricted49),
            MiuixIconEntry("Restricted5", "Restricted 5", "Restricted5 Restricted 5", MiuixIcons.Symbol.Restricted5),
            MiuixIconEntry("Restricted50", "Restricted 50", "Restricted50 Restricted 50", MiuixIcons.Symbol.Restricted50),
            MiuixIconEntry("Restricted6", "Restricted 6", "Restricted6 Restricted 6", MiuixIcons.Symbol.Restricted6),
            MiuixIconEntry("Restricted7", "Restricted 7", "Restricted7 Restricted 7", MiuixIcons.Symbol.Restricted7),
            MiuixIconEntry("Restricted8", "Restricted 8", "Restricted8 Restricted 8", MiuixIcons.Symbol.Restricted8),
            MiuixIconEntry("Restricted9", "Restricted 9", "Restricted9 Restricted 9", MiuixIcons.Symbol.Restricted9),
            MiuixIconEntry("RightEarbud", "Right Earbud", "RightEarbud Right Earbud", MiuixIcons.Symbol.RightEarbud),
            MiuixIconEntry("RightSplitScreen1", "Right Split Screen 1", "RightSplitScreen1 Right Split Screen 1 分屏 屏幕 截屏", MiuixIcons.Symbol.RightSplitScreen1),
            MiuixIconEntry("RightSplitScreen2", "Right Split Screen 2", "RightSplitScreen2 Right Split Screen 2 分屏 屏幕 截屏", MiuixIcons.Symbol.RightSplitScreen2),
            MiuixIconEntry("RingtoneMuted", "Ringtone Muted", "RingtoneMuted Ringtone Muted", MiuixIcons.Symbol.RingtoneMuted),
            MiuixIconEntry("RotateLeft", "Rotate Left", "RotateLeft Rotate Left", MiuixIcons.Symbol.RotateLeft),
            MiuixIconEntry("Save", "Save", "Save 保存", MiuixIcons.Symbol.Save),
            MiuixIconEntry("ScheduleManagement", "Schedule Management", "ScheduleManagement Schedule Management 日程", MiuixIcons.Symbol.ScheduleManagement),
            MiuixIconEntry("ScreenSize", "Screen Size", "ScreenSize Screen Size 屏幕 截屏", MiuixIcons.Symbol.ScreenSize),
            MiuixIconEntry("SearchBoxClear", "Search Box Clear", "SearchBoxClear Search Box Clear 搜索 查找 清理", MiuixIcons.Symbol.SearchBoxClear),
            MiuixIconEntry("SearchDevice", "Search Device", "SearchDevice Search Device 搜索 查找 设备", MiuixIcons.Symbol.SearchDevice),
            MiuixIconEntry("SecurityEmergency", "Security Emergency", "SecurityEmergency Security Emergency 安全", MiuixIcons.Symbol.SecurityEmergency),
            MiuixIconEntry("SecurityStatus", "Security Status", "SecurityStatus Security Status 安全", MiuixIcons.Symbol.SecurityStatus),
            MiuixIconEntry("SelectAll", "Select All", "SelectAll Select All", MiuixIcons.Symbol.SelectAll),
            MiuixIconEntry("SelfieLine1", "Selfie Line 1", "SelfieLine1 Selfie Line 1", MiuixIcons.Symbol.SelfieLine1),
            MiuixIconEntry("Send", "Send", "Send 发送", MiuixIcons.Symbol.Send),
            MiuixIconEntry("SharedMembers", "Shared Members", "SharedMembers Shared Members", MiuixIcons.Symbol.SharedMembers),
            MiuixIconEntry("ShortVideo", "Short Video", "ShortVideo Short Video 视频", MiuixIcons.Symbol.ShortVideo),
            MiuixIconEntry("Show", "Show", "Show", MiuixIcons.Symbol.Show),
            MiuixIconEntry("ShowSpeakerLabel", "Show Speaker Label", "ShowSpeakerLabel Show Speaker Label 扬声器", MiuixIcons.Symbol.ShowSpeakerLabel),
            MiuixIconEntry("Sidebar", "Sidebar", "Sidebar", MiuixIcons.Symbol.Sidebar),
            MiuixIconEntry("SidebarCollapse", "Sidebar Collapse", "SidebarCollapse Sidebar Collapse", MiuixIcons.Symbol.SidebarCollapse),
            MiuixIconEntry("SidebarExpand", "Sidebar Expand", "SidebarExpand Sidebar Expand", MiuixIcons.Symbol.SidebarExpand),
            MiuixIconEntry("SimilarFilter", "Similar Filter", "SimilarFilter Similar Filter 筛选", MiuixIcons.Symbol.SimilarFilter),
            MiuixIconEntry("Sleep", "Sleep", "Sleep", MiuixIcons.Symbol.Sleep),
            MiuixIconEntry("Slideshow", "Slideshow", "Slideshow", MiuixIcons.Symbol.Slideshow),
            MiuixIconEntry("SlowMotion", "Slow Motion", "SlowMotion Slow Motion", MiuixIcons.Symbol.SlowMotion),
            MiuixIconEntry("SmallWindowFold", "Small Window Fold", "SmallWindowFold Small Window Fold 小窗 窗口", MiuixIcons.Symbol.SmallWindowFold),
            MiuixIconEntry("SmartSpeakerWithScreen", "Smart Speaker With Screen", "SmartSpeakerWithScreen Smart Speaker With Screen 扬声器 屏幕 截屏", MiuixIcons.Symbol.SmartSpeakerWithScreen),
            MiuixIconEntry("Smile", "Smile", "Smile", MiuixIcons.Symbol.Smile),
            MiuixIconEntry("Sort2", "Sort 2", "Sort2 Sort 2 排序", MiuixIcons.Symbol.Sort2),
            MiuixIconEntry("SoundVibration", "Sound Vibration", "SoundVibration Sound Vibration 声音", MiuixIcons.Symbol.SoundVibration),
            MiuixIconEntry("SoundWave", "Sound Wave", "SoundWave Sound Wave 声音", MiuixIcons.Symbol.SoundWave),
            MiuixIconEntry("SpeedConversion", "Speed Conversion", "SpeedConversion Speed Conversion", MiuixIcons.Symbol.SpeedConversion),
            MiuixIconEntry("SpeedPlayback0Point5x", "Speed Playback 0 Point 5", "SpeedPlayback0Point5x Speed Playback 0 Point 5", MiuixIcons.Symbol.SpeedPlayback0Point5x),
            MiuixIconEntry("SpeedPlayback1x", "Speed Playback 1", "SpeedPlayback1x Speed Playback 1", MiuixIcons.Symbol.SpeedPlayback1x),
            MiuixIconEntry("Start", "Start", "Start", MiuixIcons.Symbol.Start),
            MiuixIconEntry("Steps", "Steps", "Steps", MiuixIcons.Symbol.Steps),
            MiuixIconEntry("StereoSpeaker", "Stereo Speaker", "StereoSpeaker Stereo Speaker 扬声器", MiuixIcons.Symbol.StereoSpeaker),
            MiuixIconEntry("Stylus", "Stylus", "Stylus", MiuixIcons.Symbol.Stylus),
            MiuixIconEntry("SubnetMask", "Subnet Mask", "SubnetMask Subnet Mask", MiuixIcons.Symbol.SubnetMask),
            MiuixIconEntry("SubtractSetCircleBottom", "Subtract Set Circle Bottom", "SubtractSetCircleBottom Subtract Set Circle Bottom", MiuixIcons.Symbol.SubtractSetCircleBottom),
            MiuixIconEntry("SuitableForCarWash", "Suitable For Car Wash", "SuitableForCarWash Suitable For Car Wash 汽车 出行", MiuixIcons.Symbol.SuitableForCarWash),
            MiuixIconEntry("SuitableForHeavyJacket", "Suitable For Heavy Jacket", "SuitableForHeavyJacket Suitable For Heavy Jacket", MiuixIcons.Symbol.SuitableForHeavyJacket),
            MiuixIconEntry("SuitableForLightJacket", "Suitable For Light Jacket", "SuitableForLightJacket Suitable For Light Jacket", MiuixIcons.Symbol.SuitableForLightJacket),
            MiuixIconEntry("SuitableForLongSleeves", "Suitable For Long Sleeves", "SuitableForLongSleeves Suitable For Long Sleeves", MiuixIcons.Symbol.SuitableForLongSleeves),
            MiuixIconEntry("SuitableForShortSleeves", "Suitable For Short Sleeves", "SuitableForShortSleeves Suitable For Short Sleeves", MiuixIcons.Symbol.SuitableForShortSleeves),
            MiuixIconEntry("SuitableForWindbreaker", "Suitable For Windbreaker", "SuitableForWindbreaker Suitable For Windbreaker", MiuixIcons.Symbol.SuitableForWindbreaker),
            MiuixIconEntry("SunProtectionAdvised", "Sun Protection Advised", "SunProtectionAdvised Sun Protection Advised", MiuixIcons.Symbol.SunProtectionAdvised),
            MiuixIconEntry("SuperXiaoaiMuted", "Super Xiaoai Muted", "SuperXiaoaiMuted Super Xiaoai Muted", MiuixIcons.Symbol.SuperXiaoaiMuted),
            MiuixIconEntry("Surround", "Surround", "Surround", MiuixIcons.Symbol.Surround),
            MiuixIconEntry("SwapSmallWindows", "Swap Small Windows", "SwapSmallWindows Swap Small Windows 小窗", MiuixIcons.Symbol.SwapSmallWindows),
            MiuixIconEntry("SystemPersonalization", "System Personalization", "SystemPersonalization System Personalization", MiuixIcons.Symbol.SystemPersonalization),
            MiuixIconEntry("SystemUpdate", "System Update", "SystemUpdate System Update", MiuixIcons.Symbol.SystemUpdate),
            MiuixIconEntry("Tags", "Tags", "Tags 标签", MiuixIcons.Symbol.Tags),
            MiuixIconEntry("TakePhoto", "Take Photo", "TakePhoto Take Photo 照片", MiuixIcons.Symbol.TakePhoto),
            MiuixIconEntry("Talkback", "Talkback", "Talkback", MiuixIcons.Symbol.Talkback),
            MiuixIconEntry("TemperatureConversion", "Temperature Conversion", "TemperatureConversion Temperature Conversion", MiuixIcons.Symbol.TemperatureConversion),
            MiuixIconEntry("Th1", "Th 1", "Th1 Th 1", MiuixIcons.Symbol.Th1),
            MiuixIconEntry("Th10", "Th 10", "Th10 Th 10", MiuixIcons.Symbol.Th10),
            MiuixIconEntry("Th11", "Th 11", "Th11 Th 11", MiuixIcons.Symbol.Th11),
            MiuixIconEntry("Th12", "Th 12", "Th12 Th 12", MiuixIcons.Symbol.Th12),
            MiuixIconEntry("Th13", "Th 13", "Th13 Th 13", MiuixIcons.Symbol.Th13),
            MiuixIconEntry("Th14", "Th 14", "Th14 Th 14", MiuixIcons.Symbol.Th14),
            MiuixIconEntry("Th15", "Th 15", "Th15 Th 15", MiuixIcons.Symbol.Th15),
            MiuixIconEntry("Th16", "Th 16", "Th16 Th 16", MiuixIcons.Symbol.Th16),
            MiuixIconEntry("Th17", "Th 17", "Th17 Th 17", MiuixIcons.Symbol.Th17),
            MiuixIconEntry("Th18", "Th 18", "Th18 Th 18", MiuixIcons.Symbol.Th18),
            MiuixIconEntry("Th19", "Th 19", "Th19 Th 19", MiuixIcons.Symbol.Th19),
            MiuixIconEntry("Th2", "Th 2", "Th2 Th 2", MiuixIcons.Symbol.Th2),
            MiuixIconEntry("Th20", "Th 20", "Th20 Th 20", MiuixIcons.Symbol.Th20),
            MiuixIconEntry("Th21", "Th 21", "Th21 Th 21", MiuixIcons.Symbol.Th21),
            MiuixIconEntry("Th22", "Th 22", "Th22 Th 22", MiuixIcons.Symbol.Th22),
            MiuixIconEntry("Th23", "Th 23", "Th23 Th 23", MiuixIcons.Symbol.Th23),
            MiuixIconEntry("Th24", "Th 24", "Th24 Th 24", MiuixIcons.Symbol.Th24),
            MiuixIconEntry("Th25", "Th 25", "Th25 Th 25", MiuixIcons.Symbol.Th25),
            MiuixIconEntry("Th26", "Th 26", "Th26 Th 26", MiuixIcons.Symbol.Th26),
            MiuixIconEntry("Th27", "Th 27", "Th27 Th 27", MiuixIcons.Symbol.Th27),
            MiuixIconEntry("Th28", "Th 28", "Th28 Th 28", MiuixIcons.Symbol.Th28),
            MiuixIconEntry("Th29", "Th 29", "Th29 Th 29", MiuixIcons.Symbol.Th29),
            MiuixIconEntry("Th3", "Th 3", "Th3 Th 3", MiuixIcons.Symbol.Th3),
            MiuixIconEntry("Th30", "Th 30", "Th30 Th 30", MiuixIcons.Symbol.Th30),
            MiuixIconEntry("Th31", "Th 31", "Th31 Th 31", MiuixIcons.Symbol.Th31),
            MiuixIconEntry("Th4", "Th 4", "Th4 Th 4", MiuixIcons.Symbol.Th4),
            MiuixIconEntry("Th5", "Th 5", "Th5 Th 5", MiuixIcons.Symbol.Th5),
            MiuixIconEntry("Th6", "Th 6", "Th6 Th 6", MiuixIcons.Symbol.Th6),
            MiuixIconEntry("Th7", "Th 7", "Th7 Th 7", MiuixIcons.Symbol.Th7),
            MiuixIconEntry("Th8", "Th 8", "Th8 Th 8", MiuixIcons.Symbol.Th8),
            MiuixIconEntry("Th9", "Th 9", "Th9 Th 9", MiuixIcons.Symbol.Th9),
            MiuixIconEntry("ThemeCategories", "Theme Categories", "ThemeCategories Theme Categories 主题", MiuixIcons.Symbol.ThemeCategories),
            MiuixIconEntry("ThirdPartyAppsData", "Third Party Apps Data", "ThirdPartyAppsData Third Party Apps Data", MiuixIcons.Symbol.ThirdPartyAppsData),
            MiuixIconEntry("Thumbnail", "Thumbnail", "Thumbnail", MiuixIcons.Symbol.Thumbnail),
            MiuixIconEntry("TimeLapse", "Time Lapse", "TimeLapse Time Lapse", MiuixIcons.Symbol.TimeLapse),
            MiuixIconEntry("ToggleControlShortcut", "Toggle Control Shortcut", "ToggleControlShortcut Toggle Control Shortcut 控制", MiuixIcons.Symbol.ToggleControlShortcut),
            MiuixIconEntry("TopDownloads", "Top Downloads", "TopDownloads Top Downloads", MiuixIcons.Symbol.TopDownloads),
            MiuixIconEntry("TopNavigation", "Top Navigation", "TopNavigation Top Navigation", MiuixIcons.Symbol.TopNavigation),
            MiuixIconEntry("TopSplitScreen1", "Top Split Screen 1", "TopSplitScreen1 Top Split Screen 1 分屏 屏幕 截屏", MiuixIcons.Symbol.TopSplitScreen1),
            MiuixIconEntry("TopSplitScreen2", "Top Split Screen 2", "TopSplitScreen2 Top Split Screen 2 分屏 屏幕 截屏", MiuixIcons.Symbol.TopSplitScreen2),
            MiuixIconEntry("Trim", "Trim", "Trim", MiuixIcons.Symbol.Trim),
            MiuixIconEntry("TvSoundbar", "Tv Soundbar", "TvSoundbar Tv Soundbar 电视", MiuixIcons.Symbol.TvSoundbar),
            MiuixIconEntry("TvStereo", "Tv Stereo", "TvStereo Tv Stereo 电视", MiuixIcons.Symbol.TvStereo),
            MiuixIconEntry("UmbrellaNeeded", "Umbrella Needed", "UmbrellaNeeded Umbrella Needed", MiuixIcons.Symbol.UmbrellaNeeded),
            MiuixIconEntry("UmbrellaNotNeeded", "Umbrella Not Needed", "UmbrellaNotNeeded Umbrella Not Needed", MiuixIcons.Symbol.UmbrellaNotNeeded),
            MiuixIconEntry("Underline", "Underline", "Underline", MiuixIcons.Symbol.Underline),
            MiuixIconEntry("Undo", "Undo", "Undo", MiuixIcons.Symbol.Undo),
            MiuixIconEntry("Unpin", "Unpin", "Unpin", MiuixIcons.Symbol.Unpin),
            MiuixIconEntry("Unstar", "Unstar", "Unstar", MiuixIcons.Symbol.Unstar),
            MiuixIconEntry("Update", "Update", "Update", MiuixIcons.Symbol.Update),
            MiuixIconEntry("UppercaseNumerals", "Uppercase Numerals", "UppercaseNumerals Uppercase Numerals", MiuixIcons.Symbol.UppercaseNumerals),
            MiuixIconEntry("UsageExperienceEvaluation", "Usage Experience Evaluation", "UsageExperienceEvaluation Usage Experience Evaluation", MiuixIcons.Symbol.UsageExperienceEvaluation),
            MiuixIconEntry("UsageHelp", "Usage Help", "UsageHelp Usage Help 帮助", MiuixIcons.Symbol.UsageHelp),
            MiuixIconEntry("UsbDriveBackupRestore", "Usb Drive Backup Restore", "UsbDriveBackupRestore Usb Drive Backup Restore usb 调试 备份", MiuixIcons.Symbol.UsbDriveBackupRestore),
            MiuixIconEntry("VerticalSplit", "Vertical Split", "VerticalSplit Vertical Split 分屏", MiuixIcons.Symbol.VerticalSplit),
            MiuixIconEntry("VerySusceptibleToCold", "Very Susceptible To Cold", "VerySusceptibleToCold Very Susceptible To Cold", MiuixIcons.Symbol.VerySusceptibleToCold),
            MiuixIconEntry("Videography", "Videography", "Videography", MiuixIcons.Symbol.Videography),
            MiuixIconEntry("ViewInDocumentViewer", "View In Document Viewer", "ViewInDocumentViewer View In Document Viewer 文档", MiuixIcons.Symbol.ViewInDocumentViewer),
            MiuixIconEntry("ViewWatchOnWrist", "View Watch On Wrist", "ViewWatchOnWrist View Watch On Wrist 手表", MiuixIcons.Symbol.ViewWatchOnWrist),
            MiuixIconEntry("Vlog", "Vlog", "Vlog", MiuixIcons.Symbol.Vlog),
            MiuixIconEntry("VolumeConversion", "Volume Conversion", "VolumeConversion Volume Conversion 音量", MiuixIcons.Symbol.VolumeConversion),
            MiuixIconEntry("Vr", "Vr", "Vr", MiuixIcons.Symbol.Vr),
            MiuixIconEntry("Waiting", "Waiting", "Waiting", MiuixIcons.Symbol.Waiting),
            MiuixIconEntry("WearableUniversal", "Wearable Universal", "WearableUniversal Wearable Universal", MiuixIcons.Symbol.WearableUniversal),
            MiuixIconEntry("WeatherForecastPlay", "Weather Forecast Play", "WeatherForecastPlay Weather Forecast Play 天气 播放", MiuixIcons.Symbol.WeatherForecastPlay),
            MiuixIconEntry("Webcam", "Webcam", "Webcam", MiuixIcons.Symbol.Webcam),
            MiuixIconEntry("Weeks", "Weeks", "Weeks", MiuixIcons.Symbol.Weeks),
            MiuixIconEntry("WeightConversion", "Weight Conversion", "WeightConversion Weight Conversion", MiuixIcons.Symbol.WeightConversion),
            MiuixIconEntry("WholeHouseAudio", "Whole House Audio", "WholeHouseAudio Whole House Audio 音频", MiuixIcons.Symbol.WholeHouseAudio),
            MiuixIconEntry("WiredHdmi", "Wired Hdmi", "WiredHdmi Wired Hdmi", MiuixIcons.Symbol.WiredHdmi),
            MiuixIconEntry("WlanTechnicalStandard", "Wlan Technical Standard", "WlanTechnicalStandard Wlan Technical Standard wifi 无线 网络", MiuixIcons.Symbol.WlanTechnicalStandard),
            MiuixIconEntry("WorldClock", "World Clock", "WorldClock World Clock", MiuixIcons.Symbol.WorldClock),
            MiuixIconEntry("XiaomiCard", "Xiaomi Card", "XiaomiCard Xiaomi Card 小米 卡片", MiuixIcons.Symbol.XiaomiCard),
            MiuixIconEntry("XiaomiListen", "Xiaomi Listen", "XiaomiListen Xiaomi Listen 小米", MiuixIcons.Symbol.XiaomiListen),
            MiuixIconEntry("XiaomiOneFingerLink", "Xiaomi One Finger Link", "XiaomiOneFingerLink Xiaomi One Finger Link 小米 链接", MiuixIcons.Symbol.XiaomiOneFingerLink),
            MiuixIconEntry("XiaomiSmartBand", "Xiaomi Smart Band", "XiaomiSmartBand Xiaomi Smart Band 小米", MiuixIcons.Symbol.XiaomiSmartBand),
            MiuixIconEntry("XiaomiWatchRound", "Xiaomi Watch Round", "XiaomiWatchRound Xiaomi Watch Round 小米 手表", MiuixIcons.Symbol.XiaomiWatchRound),
            MiuixIconEntry("XiaomiWatchSquare", "Xiaomi Watch Square", "XiaomiWatchSquare Xiaomi Watch Square 小米 手表", MiuixIcons.Symbol.XiaomiWatchSquare),
            MiuixIconEntry("Years", "Years", "Years", MiuixIcons.Symbol.Years),
            MiuixIconEntry("ZoomOut", "Zoom Out", "ZoomOut Zoom Out 缩放", MiuixIcons.Symbol.ZoomOut),
            MiuixIconEntry("ZoomRing", "Zoom Ring", "ZoomRing Zoom Ring 缩放", MiuixIcons.Symbol.ZoomRing),
        )
    }
}
