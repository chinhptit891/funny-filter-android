# BÁO CÁO KỸ THUẬT DỰ ÁN
# ỨNG DỤNG FUNNY FILTER TRÊN NỀN TẢNG ANDROID

## PHẦN 2. PHẦN CODE

---

## 1. Giới thiệu phần việc cá nhân

Phần việc cá nhân gồm ba chức năng nối tiếp trên ứng dụng Funny Filter: xem video filter trên Home, quay video kèm filter và nhạc nền, rồi xem lại, lưu hoặc chia sẻ video.

| STT | Chức năng | Màn hình chính | Kết quả người dùng nhận được |
|-----|-----------|----------------|------------------------------|
| 1 | Xem video filter | Home | Xem preview video mẫu, like/view/share, bấm Try Now |
| 2 | Quay video kèm filter, gắn nhạc nền | Loading, màn quay, chọn nhạc | Ghi video có overlay filter và nhạc nền tùy chọn |
| 3 | Xem lại và chia sẻ video | Result, Collection | Phát lại, lưu thư viện, chia sẻ, xóa video đã lưu |

Luồng chạy như sau. Người dùng mở ứng dụng, chọn filter trên Home và bấm Try Now. Nếu chưa có quyền camera và micro thì ứng dụng yêu cầu cấp quyền trước khi vào màn hình quay. Sau khi dừng ghi hình, màn hình kết quả cho phép lưu video, chia sẻ hoặc quay về trang chủ. Các video đã quay được lưu trong bộ nhớ nội bộ của ứng dụng và hiện lại ở tab Collection.
---

## 2. Tổ chức mã nguồn theo chức năng

### 2.1. Chức năng xem video filter

Màn hình Home do `HomeFragment` đảm nhiệm. Khi fragment được tạo, `initViews` khởi tạo ViewPager2 theo chiều dọc và thanh kéo để tải lại danh sách. `observerData` theo dõi danh sách video, trạng thái đang tải và thông báo lỗi từ `HomeViewModel`. Tải thành công thì dữ liệu được đưa vào `VideoFilterAdapter`; tải thất bại thì giao diện chuyển sang layout báo lỗi.

`HomeViewModel` tách phần lấy dữ liệu khỏi phần hiển thị. Khi khởi tạo, ViewModel gọi `loadVideos` trên luồng nền, lấy danh sách qua `VideoRepository.getVideos`, rồi cập nhật StateFlow để `HomeFragment` vẽ lại. `retryLoading` được dùng khi người dùng kéo refresh hoặc thử lại sau lỗi.

`VideoRepository` đứng giữa ViewModel và API. `getVideos` gọi `VideoApiService`, nhận JSON từ máy chủ, rồi chuyển từng phần tử sang `VideoFilterItem`. Trong bước này repository ghép đường dẫn video từ địa chỉ CDN với tên file, đồng thời đổi số like, view, share sang dạng rút gọn như 1.2K. Tầng giao diện chỉ nhận model đã sẵn sàng để hiển thị.

`VideoApiService` khai báo `getVideos` với endpoint `GET https://bblcdn.b-cdn.net/funnyfilter/data.json`. Dữ liệu trả về được parse bằng Moshi thành `VideoResponse`.

`VideoFilterAdapter` hiển thị từng video mẫu trên ViewPager. `setData` gán tên filter, các chỉ số tương tác và tạo ExoPlayer để phát preview. Video trên CDN yêu cầu header `accessKey`, nên adapter cấu hình `DefaultHttpDataSource` với header này trước khi prepare player. `attachToViewPager` theo dõi sự kiện đổi trang, tạm dừng toàn bộ video và chỉ phát trang đang xem. `onPause` và `onResume` được `MainActivity` cùng `HomeFragment` gọi khi người dùng đổi tab hoặc rời màn hình.

Khi người dùng bấm Try Now, `HomeFragment` gọi `handleTryNowClick`. Hàm này kiểm tra quyền bằng `PermissionUtils.hasRequiredPermissions`. Đủ quyền CAMERA và RECORD_AUDIO thì `Routes.startFilterActivity` mở màn hình theo category của filter. Chưa đủ quyền thì fragment lưu filter đang chọn và gọi `requestRequiredPermissions`. Sau khi được cấp quyền, ứng dụng mở luôn màn hình quay tương ứng.

| Lớp / file | Hàm chính | Vai trò trong chức năng xem filter |
|------------|-----------|-------------------------------------|
| `HomeFragment.kt` | `initViews`, `observerData`, `handleTryNowClick` | Hiển thị danh sách filter, xử lý Try Now và quyền |
| `HomeViewModel.kt` | `loadVideos`, `retryLoading` | Tải dữ liệu, giữ trạng thái loading và lỗi |
| `VideoFilterAdapter.kt` | `setData`, `attachToViewPager`, `onPause`, `onResume` | Phát preview bằng ExoPlayer trên ViewPager |
| `VideoRepository.kt` | `getVideos`, `toVideoFilterItem` | Gọi API, map JSON sang model giao diện |
| `VideoApiService.kt` | `getVideos` | API ngoài lấy `data.json` từ CDN |
| `VideoFilterItem.kt` | các thuộc tính model | Model một video filter trên Home |
| `VideoResponse.kt` | DTO Moshi | Ánh xạ JSON `video_name`, `likes`, `views`, `shares`, `category` |
| `PermissionUtils.kt` | `hasRequiredPermissions`, `requestRequiredPermissions` | Kiểm tra và xin quyền trước khi quay |
| `Routes.kt` | `startFilterActivity` | Điều hướng theo category của filter |
| `fragment_home.xml` | layout Home | ViewPager dọc và thanh refresh |
| `item_video_filter.xml` | layout item | Tên filter, thống kê và nút Try Now |

### 2.2. Chức năng quay video kèm filter và gắn nhạc nền

Sau khi chọn filter, ứng dụng đi qua `LoadingGameActivity` trước khi vào camera. Lớp này đọc category từ Intent, chạy thanh progress, rồi gọi `moveActivityLoading` để mở đúng màn hình quay. Category `FACE_DELAY_VERTICAL` mở `TimeDelayVerticalActivity`, category `DIY_DRAW_CHALLENGE_USE_NOSE` mở `DrawByNoseActivity`, còn các chủ đề dự đoán thì mở `PredictionActivity`.

`PredictionActivity` là màn hình quay tiêu biểu cho nhóm filter dùng nhận diện khuôn mặt. `initViews` chuẩn bị overlay, lấy kích thước màn hình và mở camera khi đã có quyền. CameraView gửi từng khung hình vào `processFrame`. Hàm này đưa ảnh sang ML Kit Face Detection, lấy vị trí khuôn mặt rồi cập nhật overlay kết quả. Khi bắt đầu ghi, `startRecording` phát nhạc nền nếu người dùng đã chọn bài, tạo file đầu ra bằng `CameraUtil.createVideoFile` và gọi `takeVideoSnapshot` để ghi cả hình camera lẫn lớp filter. Khi dừng ghi, `stopRecording` tắt nhạc, dừng camera và chuyển sang `ResultActivity` kèm đường dẫn video.

`TimeDelayVerticalActivity` và `TimeDelayGridActivity` thực hiện hiệu ứng Face Delay. Hai màn hình này chụp nhiều khung hình theo khoảng delay người dùng chọn, ghép thành video rồi mở `ResultActivity`. `DrawByNoseActivity` dùng landmark mũi của ML Kit để vẽ nét theo chuyển động khuôn mặt, sau đó ghi video snapshot giống các màn quay khác.

Phần nhạc nền được tách riêng. `SelectMusicActivity` hiển thị danh sách bài hát, cho nghe thử và lưu bài đã chọn khi bấm Done. `MusicViewModel` gọi `MusicRepository`, repository gọi `MusicApiService` với endpoint `GET https://bblcdn.b-cdn.net/funnyfilter/soundFilter.json`. Request gắn header `accessKey` lấy từ BuildConfig. Dữ liệu trả về là `MusicResponse` chứa danh sách `Song`.

`MusicAdapter` hiển thị từng bài hát, cho phép preview và tải file mp3 về thư mục music trong bộ nhớ ứng dụng. `MusicManagerApp` giữ trạng thái nhạc dùng chung cho các màn hình quay. `saveSelectedSong` lưu bài hát vào SharedPreferences. `playMusic` phát bài đã chọn khi bắt đầu ghi hình. `stopMusic` dừng phát khi kết thúc quay. Các Activity quay không phải tự quản lý MediaPlayer.

`MainActivity` có thêm `downloadSound1` để tải sẵn một bài nhạc mặc định từ BunnyCDN khi máy có mạng. Việc tải dùng PRDownloader và cũng gắn header `accessKey`. `CameraUtil.createVideoFile` tạo file mp4 theo thời gian thực trong thư mục Videos của ứng dụng. File này là đầu ra của quá trình quay và là đầu vào của màn hình kết quả.

| Lớp / file | Hàm chính | Vai trò trong chức năng quay video |
|------------|-----------|-------------------------------------|
| `LoadingGameActivity.kt` | `initViews`, `moveActivityLoading` | Đọc category và mở đúng màn hình quay |
| `PredictionActivity.kt` | `initViews`, `processFrame`, `startRecording`, `stopRecording` | Quay prediction bằng CameraView và ML Kit Face |
| `TimeDelayVerticalActivity.kt` | `takePhoto`, `scheduleNextCapture` | Quay hiệu ứng Face Delay dạng dọc |
| `TimeDelayGridActivity.kt` | các hàm chụp khung theo delay | Quay hiệu ứng Face Delay dạng lưới |
| `DrawByNoseActivity.kt` | `processFrame`, `startRecording` | Quay DIY Draw theo landmark mũi |
| `SelectMusicActivity.kt` | `setupRecyclerView`, `observeViewModel` | Chọn và lưu bài hát nền |
| `MusicViewModel.kt` | `loadMusic` | Tải danh sách nhạc, giữ trạng thái loading |
| `MusicAdapter.kt` | bind item, preview, download | Hiển thị bài hát, nghe thử, tải mp3 |
| `MusicRepository.kt` | `getMusic` | Gọi API nhạc và trả danh sách `Song` |
| `MusicApiService.kt` | `getMusic` | API ngoài lấy `soundFilter.json` |
| `MusicManagerApp.kt` | `saveSelectedSong`, `playMusic`, `stopMusic` | Phát và dừng nhạc khi quay |
| `Song.kt` | model bài hát | `id`, `title`, `url`, `duration` |
| `CameraUtil.kt` | `createVideoFile` | Tạo file mp4 trong `filesDir/Videos` |
| `MainActivity.kt` | `downloadSound1` | Tải sẵn nhạc mặc định từ CDN |
| `cameraview/` | preview, record snapshot | Thư viện camera dùng chung cho các màn quay |

### 2.3. Chức năng xem lại và chia sẻ video

`ResultActivity` nhận đường dẫn video qua extra `video_path`. `initViews` đọc đường dẫn này rồi gọi `setupVideoPlayer`. Video được phát bằng VideoView. Ứng dụng tạo URI qua FileProvider để chia sẻ; nếu không tạo được thì dùng đường dẫn file trực tiếp. Video phát lặp cho đến khi người dùng rời màn hình.

`onClickViews` gắn các nút trên giao diện kết quả. Back đóng màn hình. Home đưa về `MainActivity`. Share mở `VideoPreviewDialog` để xem trước. Save, TikTok, Instagram, Facebook và Other lần lượt gọi `saveVideoToGallery`, `shareToApp` hoặc `shareVideo`.

`saveVideoToGallery` sao chép file từ bộ nhớ nội bộ sang thư mục Movies. Trên Android 10 trở lên hàm này dùng MediaStore. Trên máy cũ hơn, hàm ghi file rồi gửi broadcast để hệ thống quét lại thư viện. `shareToApp` tạo Intent gửi video tới đúng package của TikTok, Instagram hoặc Facebook nếu ứng dụng đó đã được cài. `shareVideo` mở hộp chọn ứng dụng của hệ thống. Trước khi chia sẻ, `validateVideoFile` kiểm tra file còn tồn tại, đọc được, khác rỗng và đúng định dạng video.

`VideoPreviewDialog` kiểm tra file, tạo URI rồi phát video trong hộp thoại. Khi hộp thoại đóng, `ResultActivity` phát lại video chính nếu trước đó video đang chạy.

`CollectionFragment` quản lý kho video đã quay. Khi vào tab này hoặc quay lại màn hình, `loadVideosFromDirectory` đọc thư mục Videos trên luồng nền, lọc file mp4, mov, avi, sắp xếp theo thời gian mới nhất rồi đưa vào `VideoCollectionAdapter`. Người dùng bấm một video thì `playVideo` mở `ResultActivity` với đường dẫn file tương ứng. Ở chế độ xóa, người dùng chọn một hoặc nhiều video, xác nhận trên hộp thoại, sau đó `performDelete` xóa file và tải lại danh sách. `BitmapCache` lưu thumbnail để lưới Collection không phải giải mã lại khung hình mỗi lần bind item.

| Lớp / file | Hàm chính | Vai trò trong chức năng xem lại và chia sẻ |
|------------|-----------|---------------------------------------------|
| `ResultActivity.kt` | `setupVideoPlayer`, `saveVideoToGallery`, `shareVideo`, `shareToApp` | Phát lại, lưu thư viện, chia sẻ video |
| `VideoPreviewDialog.kt` | `initViews` | Xem trước video trước khi chia sẻ |
| `CollectionFragment.kt` | `loadVideosFromDirectory`, `playVideo`, `performDelete` | Liệt kê, mở và xóa video local |
| `VideoCollectionAdapter.kt` | `setSelectionMode`, `getSelectedItems` | Lưới video và chế độ chọn nhiều để xóa |
| `BitmapCache.kt` | lấy thumbnail | Cache khung hình cho Collection |
| `VideoItem.kt` | `getFormattedFileSize`, `getFormattedDate` | Model video đã quay |
| `activity_result.xml` | layout Result | Giao diện phát lại, lưu, chia sẻ |
| `fragment_collection.xml` | layout Collection | Giao diện kho video local |
| `dialog_video_preview.xml` | layout dialog | Giao diện xem trước khi chia sẻ |
| `file_paths.xml` | FileProvider | Cấp URI khi chia sẻ file nội bộ |

---

## 3. Các lớp nền và file cấu hình dùng chung

`BaseActivity` và `BaseFragment` là lớp cha của các màn hình trong phần việc cá nhân. Hai lớp này inflate DataBinding và gọi lần lượt `initViews`, `onClickViews`, `observerData` theo vòng đời. `BaseActivity` còn theo dõi kết nối mạng và ẩn thanh điều hướng để giao diện camera và video chiếm toàn màn hình.

`Routes` tập trung việc chuyển màn hình. Các hàm `startMainActivity`, `startFilterActivity`, `startLoadingActivity`, `startSelectMusicActivity` và `startResultActivity` tạo Intent, gắn extra cần thiết rồi mở Activity đích.

| Lớp / file | Vai trò |
|------------|---------|
| `BaseActivity.kt` | Base Activity: DataBinding, vòng đời, theo dõi mạng |
| `BaseFragment.kt` | Base Fragment: DataBinding và các hook giao diện |
| `Routes.kt` | Điều hướng tập trung giữa Home, Loading, quay, nhạc và Result |
| `GlobalApp.kt` | Khởi tạo Timber, `MusicManagerApp`, PRDownloader |
| `AppConstants.kt` | Key truyền dữ liệu giữa màn hình như `KEY_CATEGORY` |
| `AndroidManifest.xml` | Khai báo Activity, quyền CAMERA, RECORD_AUDIO, INTERNET, FileProvider |
| `app/build.gradle` | minSdk, targetSdk, thư viện và giá trị BuildConfig khi gọi CDN |

---

## 4. Tối ưu mã nguồn

Trong quá trình hoàn thiện, có hai điểm được chỉnh lại cho đúng với hành vi của chức năng.

| STT | Vị trí | Hiện trạng trước khi sửa | Cách xử lý |
|-----|--------|---------------------------|------------|
| 1 | `HomeViewModel.loadVideos` | Gọi `shuffled()` nhưng không gán lại, thứ tự filter trên Home không đổi | Gán danh sách sau khi xáo trộn vào StateFlow |
| 2 | `HomeFragment` xử lý quyền | Khi cấp quyền thành công, nhánh xử lý để trống, phải bấm Try Now lần nữa | Giữ filter đang chọn và mở luôn màn hình quay sau khi được cấp quyền |

Các lớp, hàm và API gọi ngoài của ba chức năng cá nhân cũng được bổ sung chú thích ngay trong mã nguồn, để khi mở file có thể đối chiếu với phần mô tả ở trên.

---

## 5. Chú thích trong lớp, hàm và API gọi ngoài

Các lớp chính đều có chú thích nhiệm vụ. `HomeFragment` được ghi là màn hình xem danh sách video filter dạng ViewPager dọc. `ResultActivity` được ghi là màn hình phát lại video, lưu thư viện và chia sẻ. `VideoApiService` ghi rõ đây là API ngoài lấy danh mục filter từ CDN, kèm endpoint cụ thể.

| Nhóm | Thành phần được chú thích | Nội dung chú thích |
|------|---------------------------|--------------------|
| Lớp giao diện | `HomeFragment`, `PredictionActivity`, `ResultActivity`, `CollectionFragment`, `SelectMusicActivity` | Nhiệm vụ của từng màn hình trong luồng xem, quay, chia sẻ |
| Lớp xử lý | `HomeViewModel`, `VideoRepository`, `MusicRepository`, `MusicManagerApp` | Cách lấy dữ liệu, giữ trạng thái và phát nhạc |
| Hàm chính | `loadVideos`, `handleTryNowClick`, `startRecording`, `setupVideoPlayer`, `saveVideoToGallery`, `shareToApp` | Việc hàm đó thực hiện trong chức năng tương ứng |
| API ngoài | `VideoApiService`, `MusicApiService`, `PredictionApiService` | Endpoint và mục đích lời gọi |

Các API gọi ngoài được chú thích ngay trên interface hoặc lớp gọi API:

| API gọi ngoài | Lớp gọi | Mục đích |
|---------------|---------|----------|
| `GET https://bblcdn.b-cdn.net/funnyfilter/data.json` | `VideoApiService` | Lấy danh sách video filter cho Home |
| `GET https://bblcdn.b-cdn.net/funnyfilter/soundFilter.json` | `MusicApiService` | Lấy danh sách nhạc nền khi quay |
| `GET https://bblcdn.b-cdn.net/funnyfilter/quiz.json` | `PredictionApiService` | Lấy bộ câu hỏi cho nhóm filter dự đoán |
| Video CDN kèm header `accessKey` | `VideoFilterAdapter`, `VideoRepository` | Phát preview video mẫu |
| `https://storage.bunnycdn.com/bblprivate/funnyfilter/sound/sound_1.mp3` | `MainActivity.downloadSound1` | Tải sẵn nhạc mặc định |

Khi mở mã nguồn trên GitHub có thể lần theo từng chức năng: `HomeFragment` và `VideoApiService` cho việc xem filter, `LoadingGameActivity` cùng các Activity quay và `MusicManagerApp` cho việc ghi hình, `ResultActivity` và `CollectionFragment` cho việc xem lại và chia sẻ.

---
#   f u n n y - f i l t e r - a n d r o i d  
 